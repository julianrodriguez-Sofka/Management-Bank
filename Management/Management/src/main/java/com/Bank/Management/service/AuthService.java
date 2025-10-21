package com.Bank.Management.service;

import com.Bank.Management.dto.request.LoginRequestDto;
import com.Bank.Management.dto.response.LoginResponseDto;

public interface AuthService {
    LoginResponseDto login(LoginRequestDto loginRequestDto);
}
