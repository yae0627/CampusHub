package com.campushub.campusbackend.domain.content.model;

import com.campushub.campusbackend.domain.content.enums.ContentType;
import com.campushub.campusbackend.domain.content.enums.DemandStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContentDomainTest {

    // === Content base class (via DemandContent) ===

    @Test
    void increaseFavoriteCount_shouldIncrement() {
        DemandContent d = new DemandContent();
        d.increaseFavoriteCount();
        assertEquals(1L, d.getFavoriteCount());
    }

    @Test
    void decreaseFavoriteCount_floorAtZero() {
        DemandContent d = new DemandContent();
        d.decreaseFavoriteCount();
        assertEquals(0L, d.getFavoriteCount());
    }

    @Test
    void incrementViewCount_shouldIncrement() {
        DemandContent d = new DemandContent();
        d.incrementViewCount();
        assertEquals(1L, d.getViewCount());
    }

    @Test
    void incrementCommentCount_shouldIncrement() {
        DemandContent d = new DemandContent();
        d.incrementCommentCount();
        assertEquals(1L, d.getCommentCount());
    }

    @Test
    void decrementCommentCount_floorAtZero() {
        DemandContent d = new DemandContent();
        d.decrementCommentCount();
        assertEquals(0L, d.getCommentCount());
    }

    @Test
    void setTitle_blank_shouldThrow() {
        DemandContent d = new DemandContent();
        assertThrows(IllegalArgumentException.class, () -> d.setTitle(""));
    }

    // === DemandContent ===

    @Test
    void demandDefaultConstructor_shouldSetOpenAndNeedAgree() {
        DemandContent d = new DemandContent();
        assertEquals(ContentType.DEMAND, d.getContentType());
        assertEquals(DemandStatus.OPEN, d.getDemandStatus());
        assertTrue(d.getIsNeedAgree());
        assertEquals(0L, d.getViewCount());
        assertNotNull(d.getCreatedDate());
    }

    @Test
    void setIsNeedAgree_null_shouldDefaultTrue() {
        DemandContent d = new DemandContent();
        d.setIsNeedAgree(null);
        assertTrue(d.getIsNeedAgree());
    }

    @Test
    void setDemandStatus_null_shouldDefaultOpen() {
        DemandContent d = new DemandContent();
        d.setDemandStatus(null);
        assertEquals(DemandStatus.OPEN, d.getDemandStatus());
    }

    @Test
    void setReward_null_shouldThrow() {
        DemandContent d = new DemandContent();
        assertThrows(NullPointerException.class, () -> d.setReward(null));
    }

    // === InformationContent ===

    @Test
    void infoDefaultConstructor_shouldSetDefaults() {
        InformationContent info = new InformationContent();
        assertEquals(ContentType.INFORMATION, info.getContentType());
        assertEquals(0L, info.getLikeCount());
        assertEquals(0L, info.getCommentCount());
    }

    @Test
    void incrementLikeCount_shouldIncrement() {
        InformationContent info = new InformationContent();
        info.incrementLikeCount();
        assertEquals(1L, info.getLikeCount());
    }

    @Test
    void decrementLikeCount_floorAtZero() {
        InformationContent info = new InformationContent();
        info.decrementLikeCount();
        assertEquals(0L, info.getLikeCount());
    }

    @Test
    void decrementLikeCount_shouldDecrease() {
        InformationContent info = new InformationContent();
        info.incrementLikeCount();
        info.incrementLikeCount();
        info.decrementLikeCount();
        assertEquals(1L, info.getLikeCount());
    }

    @Test
    void setLikeCount_null_shouldDefaultZero() {
        InformationContent info = new InformationContent();
        info.setLikeCount(null);
        assertEquals(0L, info.getLikeCount());
    }

    @Test
    void incrementLikeCount_nullLikeCount_shouldStartFromZero() {
        InformationContent info = new InformationContent();
        info.setLikeCount(null);
        info.incrementLikeCount();
        assertEquals(1L, info.getLikeCount());
    }

    // === Favorite ===

    @Test
    void favoriteCreate_shouldInitializeFields() {
        Favorite f = Favorite.create(10L, 100L, ContentType.DEMAND);

        assertEquals(10L, f.getUserId());
        assertEquals(100L, f.getContentId());
        assertEquals(ContentType.DEMAND, f.getContentType());
        assertNotNull(f.getCreatedDate());
    }

    @Test
    void favoriteCreate_withInfoType() {
        Favorite f = Favorite.create(10L, 200L, ContentType.INFORMATION);
        assertEquals(ContentType.INFORMATION, f.getContentType());
    }

    @Test
    void favoriteSetUserId_null_shouldThrow() {
        Favorite f = new Favorite();
        assertThrows(NullPointerException.class, () -> f.setUserId(null));
    }

    @Test
    void favoriteSetContentId_null_shouldThrow() {
        Favorite f = new Favorite();
        assertThrows(NullPointerException.class, () -> f.setContentId(null));
    }

    @Test
    void favoriteSetCreatedDate_null_shouldUseNow() {
        Favorite f = new Favorite();
        f.setCreatedDate(null);
        assertNotNull(f.getCreatedDate());
    }
}
