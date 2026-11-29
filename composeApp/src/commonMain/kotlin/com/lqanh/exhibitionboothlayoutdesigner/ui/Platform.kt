package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.ui.Modifier

/** Pads content above the on-screen keyboard where there is one (mobile); no-op on desktop. */
expect fun Modifier.keyboardPadding(): Modifier
