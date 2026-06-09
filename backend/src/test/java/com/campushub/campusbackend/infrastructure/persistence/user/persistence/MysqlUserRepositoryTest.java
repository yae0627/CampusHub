package com.campushub.campusbackend.infrastructure.persistence.user.persistence;

import com.campushub.campusbackend.domain.user.enums.Campus;
import com.campushub.campusbackend.domain.user.enums.Identity;
import com.campushub.campusbackend.domain.user.enums.UserStatus;
import com.campushub.campusbackend.domain.user.model.User;
import com.campushub.campusbackend.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(MysqlUserRepository.class)
class MysqlUserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User savedUser;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setStudentId("123456789");
        user.setPasswordHash("hashed_pw");
        user.setNickname("TestUser");
        user.setCampus(Campus.XIANLIN);
        user.setEmail("test@example.com");
        user.setIdentity(Identity.NORMAL);
        user.setStatus(UserStatus.NORMAL);
        user.setRegistrationDate(LocalDateTime.now());
        userRepository.save(user);
        savedUser = user;
    }

    @Test
    void save_shouldPersistAndReturnWithId() {
        assertNotNull(savedUser.getUserId());
        assertEquals("123456789", savedUser.getStudentId());
        assertEquals("TestUser", savedUser.getNickname());
    }

    @Test
    void findById_existing_shouldReturnUser() {
        Optional<User> result = userRepository.findById(savedUser.getUserId());

        assertTrue(result.isPresent());
        assertEquals("123456789", result.get().getStudentId());
    }

    @Test
    void findById_notExisting_shouldReturnEmpty() {
        Optional<User> result = userRepository.findById(99999L);
        assertTrue(result.isEmpty());
    }

    @Test
    void findByStudentId_existing_shouldReturnUser() {
        Optional<User> result = userRepository.findByStudentId("123456789");

        assertTrue(result.isPresent());
        assertEquals(savedUser.getUserId(), result.get().getUserId());
    }

    @Test
    void findByStudentId_notExisting_shouldReturnEmpty() {
        Optional<User> result = userRepository.findByStudentId("000000000");
        assertTrue(result.isEmpty());
    }

    @Test
    void existsByStudentId_existing_shouldReturnTrue() {
        assertTrue(userRepository.existsByStudentId("123456789"));
    }

    @Test
    void existsByStudentId_notExisting_shouldReturnFalse() {
        assertFalse(userRepository.existsByStudentId("000000000"));
    }

    @Test
    void findAll_shouldReturnAllUsers() {
        List<User> users = userRepository.findAll();
        assertFalse(users.isEmpty());
    }

    @Test
    void findAllByIds_shouldReturnMatchingUsers() {
        List<User> users = userRepository.findAllByIds(List.of(savedUser.getUserId()));

        assertEquals(1, users.size());
        assertEquals(savedUser.getUserId(), users.get(0).getUserId());
    }

    @Test
    void findAllByIds_emptyList_shouldReturnEmpty() {
        List<User> users = userRepository.findAllByIds(List.of());
        assertTrue(users.isEmpty());
    }

    @Test
    void findUsers_byKeyword_shouldMatchStudentId() {
        List<User> users = userRepository.findUsers("123456789", null, 1, 10);

        assertEquals(1, users.size());
        assertEquals("123456789", users.get(0).getStudentId());
    }

    @Test
    void findUsers_byNickname_shouldMatch() {
        List<User> users = userRepository.findUsers("TestUser", null, 1, 10);

        assertEquals(1, users.size());
        assertEquals("TestUser", users.get(0).getNickname());
    }

    @Test
    void findUsers_byEmail_shouldMatch() {
        List<User> users = userRepository.findUsers("test@example.com", null, 1, 10);

        assertEquals(1, users.size());
    }

    @Test
    void findUsers_byStatus_shouldFilter() {
        List<User> users = userRepository.findUsers(null, UserStatus.NORMAL, 1, 10);
        assertFalse(users.isEmpty());

        List<User> bannedUsers = userRepository.findUsers(null, UserStatus.BANNED, 1, 10);
        assertTrue(bannedUsers.isEmpty());
    }

    @Test
    void findUsers_noMatch_shouldReturnEmpty() {
        List<User> users = userRepository.findUsers("nonexistent_xyz", null, 1, 10);
        assertTrue(users.isEmpty());
    }

    @Test
    void countUsers_shouldReturnCorrectCount() {
        long count = userRepository.countUsers(null, null);
        assertTrue(count >= 1);

        long countByStatus = userRepository.countUsers(null, UserStatus.NORMAL);
        assertTrue(countByStatus >= 1);
    }
}
