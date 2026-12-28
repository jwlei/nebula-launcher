package com.supernova.launcher.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: work that is done to its end once it is asked for, a setting's write
// above all: closing the screen it was asked on cancels the screen's scope, and
// with it a write still waiting for the one before (#760). ATOMIC, since a
// plain launch is dropped when the scope ends before it had its turn. It holds
// the screen's view model until it is done and no longer, and ends with the
// process like any other work, so it must not wait for the screen.
@OptIn(DelicateCoroutinesApi::class)
internal fun CoroutineScope.launchToEnd(block: suspend () -> Unit): Job =
    launch(start = CoroutineStart.ATOMIC) { withContext(NonCancellable) { block() } }
