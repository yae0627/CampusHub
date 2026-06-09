package com.campushub.campusbackend.infrastructure.persistence.credit.persistence;

import com.campushub.campusbackend.domain.credit.model.Credit;
import com.campushub.campusbackend.domain.credit.model.CreditRecord;
import com.campushub.campusbackend.domain.credit.enums.CreditChangeType;
import com.campushub.campusbackend.domain.credit.repository.CreditRepository;
import com.campushub.campusbackend.domain.credit.repository.CreditRecordRepository;
import com.campushub.campusbackend.application.credit.dto.request.CreditRecordListQuery;
import com.campushub.campusbackend.support.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import({MysqlCreditRepository.class, MysqlCreditRecordRepository.class})
class MysqlCreditRepositoryTest {

    @Autowired
    private CreditRepository creditRepository;
    @Autowired
    private CreditRecordRepository creditRecordRepository;

    private Credit savedCredit;

    @BeforeEach
    void setUp() {
        Credit credit = TestDataFactory.createCredit(10L, 80.0);
        creditRepository.save(credit);
        savedCredit = credit;
    }

    @Test
    void save_shouldPersistWithId() {
        assertNotNull(savedCredit.getCreditId());
        assertEquals(80.0, savedCredit.getCreditScore());
    }

    @Test
    void findByUserId_existing_shouldReturnCredit() {
        var result = creditRepository.findByUserId(10L);
        assertTrue(result.isPresent());
        assertEquals(80.0, result.get().getCreditScore());
    }

    @Test
    void findByUserId_notExisting_shouldReturnEmpty() {
        var result = creditRepository.findByUserId(999L);
        assertTrue(result.isEmpty());
    }

    @Test
    void findByUserIds_shouldReturnMap() {
        Map<Long, Credit> map = creditRepository.findByUserIds(List.of(10L, 999L));
        assertEquals(1, map.size());
        assertTrue(map.containsKey(10L));
    }

    @Test
    void existsByUserId_shouldReturnTrue() {
        assertTrue(creditRepository.existsByUserId(10L));
        assertFalse(creditRepository.existsByUserId(999L));
    }

    @Test
    void creditRecord_saveAndFind_shouldWork() {
        CreditRecord record = CreditRecord.createRecord(10L, 5.0, CreditChangeType.REVIEW_RATING, null);
        creditRecordRepository.save(record);

        List<CreditRecord> records = creditRecordRepository.findByUserId(10L, new CreditRecordListQuery());
        assertFalse(records.isEmpty());
    }

    @Test
    void creditRecord_count_shouldWork() {
        CreditRecord record = CreditRecord.createRecord(10L, 3.0, CreditChangeType.REVIEW_RATING, null);
        creditRecordRepository.save(record);

        long count = creditRecordRepository.countByUserId(10L);
        assertTrue(count >= 1);
    }
}
