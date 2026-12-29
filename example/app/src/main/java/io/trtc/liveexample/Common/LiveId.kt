package io.trtc.liveexample.Common

import io.trtc.liveexample.R

// The SDK URL uses '?' to introduce playback parameters.
internal fun liveIdError(id: String): Int? = when {
    id.isBlank() || id.toByteArray().size > 48 -> R.string.common_invalid_live_id
    '?' in id -> R.string.common_invalid_live_id_question_mark
    else -> null
}
