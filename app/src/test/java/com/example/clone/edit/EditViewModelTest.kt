package com.example.clone.edit

import com.example.clone.model.ColorAdjustments
import com.example.clone.model.FilterPreset
import com.example.clone.model.MediaItem
import com.example.clone.model.TextStyle
import com.example.clone.model.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditViewModelTest {

    private fun createViewModelWithClip(durationMs: Long = 6000L): EditViewModel {
        val vm = EditViewModel()
        vm.importMediaItems(
            listOf(
                MediaItem(
                    uri = "content://media/external/video/media/1",
                    name = "TestClip.mp4",
                    durationMs = durationMs,
                    isVideo = true
                )
            )
        )
        return vm
    }

    @Test
    fun splitClip_splitsAtPlayheadWithCorrectStartOffsetAndUndo() {
        val vm = createViewModelWithClip(6000L)
        vm.seekTo(2500L)
        vm.splitSelectedClip()

        val videoClips = vm.uiState.value.project.tracks.first { it.type == TrackType.VIDEO }.clips
        assertEquals(2, videoClips.size)
        assertEquals(0L, videoClips[0].startTimeMs)
        assertEquals(2500L, videoClips[0].endTimeMs)
        assertEquals(2500L, videoClips[1].startTimeMs)
        assertEquals(6000L, videoClips[1].endTimeMs)
        assertEquals(2500L, videoClips[1].startOffsetMs)

        assertTrue(vm.uiState.value.canUndo)
        vm.undo()
        val restoredClips = vm.uiState.value.project.tracks.first { it.type == TrackType.VIDEO }.clips
        assertEquals(1, restoredClips.size)
        assertEquals(6000L, restoredClips[0].durationMs)
    }

    @Test
    fun speedChange_scalesFromOriginalDurationWithoutCompounding() {
        val vm = createViewModelWithClip(6000L)
        vm.updateSelectedClipSpeed(2.0f, continuous = true)
        vm.updateSelectedClipSpeed(3.0f, continuous = true)
        vm.commitContinuousEdit()

        val clip = vm.getSelectedClip()!!
        assertEquals(3.0f, clip.speed, 0.001f)
        assertEquals(2000L, clip.durationMs)
        assertEquals(6000L, clip.originalDurationMs)

        // Undo restores original speed & duration in one step
        vm.undo()
        val restored = vm.getSelectedClip()!!
        assertEquals(1.0f, restored.speed, 0.001f)
        assertEquals(6000L, restored.durationMs)
    }

    @Test
    fun volumeFilterAndAdjustments_updateSelectedClip() {
        val vm = createViewModelWithClip()

        vm.updateSelectedClipVolume(1.5f)
        assertEquals(1.5f, vm.getSelectedClip()!!.volume, 0.001f)

        val filter = FilterPreset("cinematic", "Cinematic", "Movie", intensity = 0.8f)
        vm.applyFilterToSelectedClip(filter)
        assertEquals("cinematic", vm.getSelectedClip()!!.selectedFilter.id)
        assertEquals(0.8f, vm.getSelectedClip()!!.selectedFilter.intensity, 0.001f)

        val adjustments = ColorAdjustments(brightness = 25f, contrast = 15f, saturation = -10f, vignette = 40f)
        vm.updateColorAdjustments(adjustments)
        assertEquals(adjustments, vm.getSelectedClip()!!.colorAdjustments)

        vm.resetColorAdjustments()
        assertEquals(ColorAdjustments(), vm.getSelectedClip()!!.colorAdjustments)
    }

    @Test
    fun textAudioRatioAndDelete_allWorkCorrectly() {
        val vm = createViewModelWithClip(8000L)

        // Add & update text overlay
        vm.seekTo(1000L)
        vm.addTextOverlay("Halo Dunia", TextStyle(fontSizeSp = 24, textColorHex = "#FF3B30", isBold = true))
        val textClip = vm.uiState.value.project.tracks.first { it.type == TrackType.TEXT }.clips.single()
        assertEquals("Halo Dunia", textClip.textContent)
        assertEquals("#FF3B30", textClip.textStyle.textColorHex)

        vm.updateTextOverlay(textClip.clipId, "Teks Diedit", textClip.textStyle.copy(fontSizeSp = 30))
        val updatedText = vm.uiState.value.project.tracks.first { it.type == TrackType.TEXT }.clips.single()
        assertEquals("Teks Diedit", updatedText.textContent)
        assertEquals(30, updatedText.textStyle.fontSizeSp)

        // Add music track
        vm.addAudioTrack("Beat.mp3", mediaUri = "file:///cache/beat.wav", durationMs = 5000L)
        val audioClip = vm.uiState.value.project.tracks.first { it.type == TrackType.AUDIO }.clips.single()
        assertEquals("file:///cache/beat.wav", audioClip.mediaUri)

        // Change aspect ratio
        vm.changeAspectRatio("16:9")
        assertEquals("16:9", vm.uiState.value.project.aspectRatio)

        // Delete selected clip (audioClip is currently selected)
        assertNotNull(vm.uiState.value.selectedClipId)
        vm.deleteSelectedClip()
        assertTrue(vm.uiState.value.project.tracks.first { it.type == TrackType.AUDIO }.clips.isEmpty())
        assertFalse(vm.uiState.value.project.tracks.first { it.type == TrackType.VIDEO }.clips.isEmpty())
    }
}
