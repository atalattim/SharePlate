package com.shareplate.security;

import com.shareplate.entity.User;
import com.shareplate.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class SharePlateUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public SharePlateUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email == null ? "" : email.trim())
            .orElseThrow(() -> new UsernameNotFoundException("No account found for email: " + email));
        return new SharePlateUserDetails(user);
    }
}
