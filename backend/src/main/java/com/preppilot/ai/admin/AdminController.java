package com.preppilot.ai.admin;

import java.util.Map;

import com.preppilot.ai.user.Role;
import com.preppilot.ai.user.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Long>> overview() {
        long totalUsers = userRepository.count();
        long studentCount = userRepository.countByRole(Role.STUDENT);
        long adminCount = userRepository.countByRole(Role.ADMIN);
        return ResponseEntity.ok(Map.of(
                "totalUsers", totalUsers,
                "studentCount", studentCount,
                "adminCount", adminCount
        ));
    }
}
