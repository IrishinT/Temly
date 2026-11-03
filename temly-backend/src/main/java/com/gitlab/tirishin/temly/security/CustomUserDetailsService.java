package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.common.utils.DataMaskingUtils;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .map(SecurityUser::fromEntity)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + DataMaskingUtils.maskEmail(email)));
    }
}