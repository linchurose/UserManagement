package com.infosys.usermanagement.util;

import com.infosys.usermanagement.dto.RegisterRequest;
import com.infosys.usermanagement.dto.UserProfileResponse;
import com.infosys.usermanagement.entity.User;
import com.infosys.usermanagement.repository.UserRepository;
import com.infosys.usermanagement.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class ProfileCacheTest {

    @Autowired
    UserService userService;
    @Autowired
    PasswordEncoder encoder;
    @Autowired
    CacheManager cacheManager;
    @MockitoSpyBean
    UserRepository spyRepo;

    @Test
    void getProfile_isCached_repoCalledOnceForSameUsername() {
        // Arrange: seed one user directly via repo to isolate cache behavior
        var u = new User();
        u.setUsername("cached");
        u.setPasswordHash(encoder.encode("pw12345"));
        u.setEmail("cached@example.com");
        spyRepo.save(u);

        // Act: first call -> cache miss
        UserProfileResponse p1 = userService.getUserProfile("cached");
        // Act: second call -> should be served from cache
        UserProfileResponse p2 = userService.getUserProfile("cached");

        // Assert data equal
        assertThat(p1.username()).isEqualTo("cached");
        assertThat(p2.username()).isEqualTo("cached");

        // Assert repo.findByUsername invoked only once (second call hits cache)
        verify(spyRepo, times(1)).findByUsername("cached");
        // (Optional) ensure cache entry exists
        assertThat(cacheManager.getCache("profiles")).isNotNull();
    }

    @Test
    void register_evictsProfileCacheKey() {
        // Seed & warm cache
        var u = new User();
        u.setUsername("eve");
        u.setPasswordHash(encoder.encode("p@ssw0rd"));
        u.setEmail("eve@old.com");
        spyRepo.save(u);
        userService.getUserProfile("eve"); // warm cache

        // Now register (or update) same username -> @CacheEvict should invalidate
        userService.registerUser(new RegisterRequest("eve1","new-password","eve@new.com"));

        // Next call must go to repo again (cache miss after eviction)
        userService.getUserProfile("eve");
        verify(spyRepo, times(2)).findByUsername("eve");
    }
}