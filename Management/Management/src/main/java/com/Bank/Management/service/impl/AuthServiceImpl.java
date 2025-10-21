package com.Bank.Management.service.impl;

import com.Bank.Management.dto.request.LoginRequestDto;
import com.Bank.Management.dto.response.LoginResponseDto;
import com.Bank.Management.entity.User;
import com.Bank.Management.entity.BankAccount;
import com.Bank.Management.exception.DataNotFoundException;
import com.Bank.Management.exception.InvalidOperationException;
import com.Bank.Management.repository.UserRepository;
import com.Bank.Management.repository.BankAccountRepository;
import com.Bank.Management.mapper.BankAccountMapper;
import com.Bank.Management.dto.response.BankAccountResponseDto;
import com.Bank.Management.service.AuthService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;
import java.util.Set;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final BankAccountRepository bankAccountRepository;
    private final BankAccountMapper bankAccountMapper;

    public AuthServiceImpl(UserRepository userRepository, BankAccountRepository bankAccountRepository, BankAccountMapper bankAccountMapper) {
        this.userRepository = userRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.bankAccountMapper = bankAccountMapper;
    }

    @Override
    @Transactional
    public LoginResponseDto login(LoginRequestDto loginRequestDto) {
        User user = userRepository.findByEmail(loginRequestDto.getEmail())
                .orElseThrow(() -> new DataNotFoundException(loginRequestDto.getEmail(), "Usuario"));

        if (!user.getPassword().equals(loginRequestDto.getPassword())) {
            throw new InvalidOperationException("Contraseña incorrecta.");
        }

        if (user.getBankAccounts().isEmpty()) {
            BankAccount newAccount = new BankAccount();
            newAccount.setUser(user);
            newAccount.setBalance(0.0);
            newAccount.setAccountNumber(generateUniqueAccountNumber());

            bankAccountRepository.save(newAccount);

            Set<BankAccount> updatedAccounts = user.getBankAccounts();
            updatedAccounts.add(newAccount);
            user.setBankAccounts(updatedAccounts);
            userRepository.save(user);
        }

        return new LoginResponseDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                "Inicio de sesión exitoso."
        );
    }

    private String generateUniqueAccountNumber() {
        String newAccountNumber;
        do {
            newAccountNumber = generateRandomAccountNumber();
        } while (bankAccountRepository.findByAccountNumber(newAccountNumber).isPresent());
        return newAccountNumber;
    }

    private String generateRandomAccountNumber() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        sb.append("45");
        for (int i = 0; i < 8; i++) {
            sb.append(random.nextInt(10));
        }
        sb.append("-");
        sb.append(random.nextInt(10));
        sb.append(random.nextInt(10));
        return sb.toString();
    }
}



