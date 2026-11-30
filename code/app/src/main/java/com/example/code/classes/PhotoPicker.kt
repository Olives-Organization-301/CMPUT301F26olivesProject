package com.example.code.classes

/** What rememberPhotoPicker returns: whether a photo is being processed, plus the two ways to
 *  get one. Destructure it as `val (processing, takePhoto, choosePhoto) = rememberPhotoPicker { ... }`.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property processing  True while a picked/taken photo is being shrunk and encoded
 * @property takePhoto   Opens the camera
 * @property choosePhoto Opens the photo picker (images only)
 */
internal data class PhotoPicker(
    val processing: Boolean,
    val takePhoto: () -> Unit,
    val choosePhoto: () -> Unit
)
