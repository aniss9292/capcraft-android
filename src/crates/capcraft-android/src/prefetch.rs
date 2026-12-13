// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer and Concat contributors
// SPDX-FileCopyrightText: 2026 CapCraft contributors

//! Decoding ahead of the playhead, for the phone's preview.
//!
//! The preview asks for the frames ahead of the playhead on every frame it
//! draws - sixty times a second while it plays - so the request cannot be a
//! thread of its own each time: that is sixty threads a second, each with a
//! stack of its own, in an address space a phone has little of. And a thread
//! that cannot be created is a panic, which on a 32-bit phone under memory
//! pressure is the crash the preview was blamed for.
//!
//! So there is one thread, and one request: the newest replaces the one
//! before it, and the thread carries out the last one it was given. The
//! frames ahead of where the playhead is now are the ones worth having, and
//! the ones ahead of where it was are not.

use std::sync::{Arc, Condvar, Mutex};

use concat_export::ExportClip;
use concat_host::preview::{FrameSpec, Monitor};
use concat_project::DocumentSettings;

/// What the thread is asked to decode ahead of.
struct Request {
    /// The clips to draw, shared with the session that owns them.
    clips: Arc<Vec<ExportClip>>,
    /// The document's settings.
    settings: DocumentSettings,
    /// The instant and the size to draw at.
    spec: FrameSpec,
    /// How many instants ahead to decode.
    ahead: u32,
}

/// The one thread that decodes ahead, and the request it is to carry out.
pub(crate) struct Prefetcher {
    request: Arc<Mutex<Option<Request>>>,
    wake: Arc<Condvar>,
}

impl Prefetcher {
    /// Starts the thread that carries the requests out.
    pub(crate) fn start(monitor: Monitor) -> Self {
        let prefetcher = Prefetcher {
            request: Arc::new(Mutex::new(None)),
            wake: Arc::new(Condvar::new()),
        };
        let request = Arc::clone(&prefetcher.request);
        let wake = Arc::clone(&prefetcher.wake);
        // A thread that cannot be started is not fatal: the preview draws
        // the frame it was asked for, a little more slowly, and says so.
        if let Err(error) = std::thread::Builder::new()
            .name("capcraft-prefetch".to_owned())
            .spawn(move || work(&request, &wake, monitor))
        {
            log::error!("the prefetch thread could not start: {error}");
        }
        prefetcher
    }

    /// Asks for the frames ahead of the playhead to be decoded. The newest
    /// request replaces any that has not been started; one already being
    /// carried out is left to finish.
    pub(crate) fn ask(
        &self,
        clips: Arc<Vec<ExportClip>>,
        settings: DocumentSettings,
        spec: FrameSpec,
        ahead: u32,
    ) {
        let mut slot = self
            .request
            .lock()
            .unwrap_or_else(|poisoned| poisoned.into_inner());
        *slot = Some(Request {
            clips,
            settings,
            spec,
            ahead,
        });
        drop(slot);
        self.wake.notify_all();
    }
}

/// The thread's loop: wait for a request, carry it out, wait for the next.
fn work(request: &Mutex<Option<Request>>, wake: &Condvar, monitor: Monitor) {
    loop {
        let Some(taken) = next(request, wake) else {
            return;
        };
        monitor.prefetch(taken.clips, &taken.settings, taken.spec, taken.ahead);
    }
}

/// Waits for a request, and takes it.
fn next(request: &Mutex<Option<Request>>, wake: &Condvar) -> Option<Request> {
    let mut slot = request
        .lock()
        .unwrap_or_else(|poisoned| poisoned.into_inner());
    loop {
        if let Some(taken) = slot.take() {
            return Some(taken);
        }
        slot = wake
            .wait(slot)
            .unwrap_or_else(|poisoned| poisoned.into_inner());
    }
}
