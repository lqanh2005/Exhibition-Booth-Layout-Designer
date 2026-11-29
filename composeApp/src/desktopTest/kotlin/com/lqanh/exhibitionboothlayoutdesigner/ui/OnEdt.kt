package com.lqanh.exhibitionboothlayoutdesigner.ui

import javax.swing.SwingUtilities

/**
 * Runs [block] on the Swing event thread. Compose Desktop's global snapshot manager lives on that
 * thread; driving a scene from the JUnit thread at the same time can deadlock (two threads, two locks).
 */
fun <T> onEdt(block: () -> T): T {
    if (SwingUtilities.isEventDispatchThread()) return block()
    var result: Result<T>? = null
    SwingUtilities.invokeAndWait { result = runCatching(block) }
    return result!!.getOrThrow()
}
