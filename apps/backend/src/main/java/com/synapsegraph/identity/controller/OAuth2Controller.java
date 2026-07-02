package com.synapsegraph.identity.controller;

import com.synapsegraph.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth/oauth2")
@Tag(name = "OAuth2")
public class OAuth2Controller {

    @GetMapping("/providers")
    public ApiResponse<List<Map<String, String>>> getProviders() {
        List<Map<String, String>> providers = List.of(
                Map.of("provider", "google", "authUrl", "/oauth2/authorization/google")
        );
        return ApiResponse.success(providers);
    }
}
