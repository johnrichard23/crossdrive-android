package com.crossdrivemissions.crossdrive.models

import com.crossdrivemissions.crossdrive.features.stories.StoriesSampleData
import com.crossdrivemissions.crossdrive.features.stories.photoCaption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class StoryTest {
    @Test
    fun `consentedMedia filters out items without consent and insecure film URLs`() {
        val story =
            Story(
                id = "s1",
                title = "Behia",
                summary = "Summary",
                publishedAt = Instant.parse("2026-11-20T08:00:00Z"),
                media =
                    listOf(
                        StoryMedia(
                            id = "p1",
                            kind = StoryMediaKind.Photo,
                            url = "https://example.com/1.jpg",
                            hasConsent = false,
                        ),
                        StoryMedia(
                            id = "p2",
                            kind = StoryMediaKind.Photo,
                            url = "https://example.com/2.jpg",
                            hasConsent = true,
                        ),
                        StoryMedia(
                            id = "v1",
                            kind = StoryMediaKind.Video,
                            url = "http://insecure.example.com/film",
                            hasConsent = true,
                        ),
                    ),
            )

        assertEquals(1, story.photos.size)
        assertEquals("p2", story.photos.first().id)
        assertNull(story.film)
        assertEquals(StoryMark.None, story.mark)
    }

    @Test
    fun `mark prioritizes Video over multiple photos and marks photo sets when greater than one`() {
        val videoAndPhotos =
            Story(
                id = "s1",
                title = "Mixed",
                summary = "",
                publishedAt = Instant.parse("2026-11-20T08:00:00Z"),
                media =
                    listOf(
                        StoryMedia(id = "p1", kind = StoryMediaKind.Photo, url = "https://example.com/1.jpg"),
                        StoryMedia(id = "p2", kind = StoryMediaKind.Photo, url = "https://example.com/2.jpg"),
                        StoryMedia(id = "v1", kind = StoryMediaKind.Video, url = "https://example.com/film"),
                    ),
            )
        val photoSet =
            videoAndPhotos.copy(
                id = "s2",
                media = videoAndPhotos.media.filter { it.kind == StoryMediaKind.Photo },
            )

        assertEquals(StoryMark.Video, videoAndPhotos.mark)
        assertEquals(StoryMark.Photos(2), photoSet.mark)
    }

    @Test
    fun `photoCaption falls back to story title when caption is blank`() {
        val withCaption =
            StoryMedia(
                id = "p1",
                kind = StoryMediaKind.Photo,
                url = "https://example.com/1.jpg",
                caption = "  Kids singing  ",
            )
        val blankCaption = withCaption.copy(caption = "   ")

        assertEquals("Kids singing", photoCaption(withCaption, "Fallback Title"))
        assertEquals("Fallback Title", photoCaption(blankCaption, "Fallback Title"))
    }

    @Test
    fun `StoriesSampleData resolves home latest story id and returns null for unknown`() {
        assertNotNull(StoriesSampleData.storyFor("behia-2025"))
        assertNull(StoriesSampleData.storyFor("missing-story"))
    }
}
