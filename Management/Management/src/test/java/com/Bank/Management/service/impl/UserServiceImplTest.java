package com.Bank.Management.service.impl;

import com.Bank.Management.dto.request.BankAccountRequestDto;
import com.Bank.Management.dto.request.UpdateUserDTO;
import com.Bank.Management.dto.request.UserRegistrationDto;
import com.Bank.Management.dto.response.BankAccountResponseDto;
import com.Bank.Management.dto.response.UserResponseDto;
import com.Bank.Management.entity.User;
import com.Bank.Management.exception.DataNotFoundException;
import com.Bank.Management.exception.DuplicatedDataException;
import com.Bank.Management.mapper.UserMapper;
import com.Bank.Management.repository.UserRepository;
import com.Bank.Management.service.BankAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private UserServiceImpl userServiceImpl;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private BankAccountService bankAccountService;

    private User userTest;
    private UserRegistrationDto registerDto;
    private UserResponseDto responseDto;
    private final String TEST_EMAIL = "test@bank.com";
    private final Long TEST_ID = 1L;
    private final String TEST_DNI = "12345678X";
    private final String NEW_DNI = "98765432Y";

    @BeforeEach
    void setUp() {
        userServiceImpl = new UserServiceImpl(userRepository, userMapper, bankAccountService);

        userTest = new User();
        userTest.setId(TEST_ID);
        userTest.setUsername("TestUser");
        userTest.setEmail(TEST_EMAIL);
        userTest.setPassword("hashed_password");
        userTest.setDni(TEST_DNI);

        registerDto = new UserRegistrationDto(
                TEST_DNI,
                "TestUser",
                TEST_EMAIL,
                "securePwd123"
        );

        responseDto = new UserResponseDto(
                TEST_ID,
                TEST_DNI,
                "TestUser",
                TEST_EMAIL,
                "CUSTOMER",
                new ArrayList<BankAccountResponseDto>()
        );
    }

    // ✅ Registro de Usuario (registerUser) - Caso de Éxito
    @Test
    void registerUser_Success_ReturnsSavedUser() {
        when(userRepository.existsByDni(registerDto.getDni())).thenReturn(false);
        when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.empty());
        when(userMapper.toUser(any(UserRegistrationDto.class))).thenReturn(userTest);
        when(userRepository.save(any(User.class))).thenReturn(userTest);
        when(userMapper.toUserResponseDto(any(User.class))).thenReturn(responseDto);

        var result = userServiceImpl.registerUser(registerDto);

        assertAll("User registration successful",
                () -> assertInstanceOf(UserResponseDto.class, result),
                () -> assertEquals(TEST_ID, result.getId())
        );

        verify(userRepository).existsByDni(registerDto.getDni());
        verify(userRepository).findByEmail(TEST_EMAIL);
        verify(userRepository).save(userTest);
        verify(userMapper).toUser(registerDto);
        verify(bankAccountService).createAccount(any(BankAccountRequestDto.class));
    }

    // ❌ Registro de Usuario - Falla por Email duplicado
    @Test
    void registerUser_Fails_ThrowsDuplicatedDataException() {
        when(userRepository.existsByDni(registerDto.getDni())).thenReturn(false);
        when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(Optional.of(userTest));

        assertThrows(DuplicatedDataException.class, () -> userServiceImpl.registerUser(registerDto));

        verify(userRepository).existsByDni(registerDto.getDni());
        verify(userRepository).findByEmail(TEST_EMAIL);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(userMapper);
    }

    // ❌ Registro de Usuario - Falla por DNI duplicado
    @Test
    void registerUser_Fails_ThrowsDuplicatedDniException() {
        when(userRepository.existsByDni(registerDto.getDni())).thenReturn(true);

        assertThrows(DuplicatedDataException.class, () -> userServiceImpl.registerUser(registerDto));

        verify(userRepository).existsByDni(registerDto.getDni());
        verify(userRepository, never()).findByEmail(any());
        verify(userRepository, never()).save(any());
        verifyNoInteractions(userMapper);
    }

    // ✅ Obtener Usuario por ID - Éxito
    @Test
    void getUserById_Success_ReturnsUser() {
        when(userRepository.findById(TEST_ID)).thenReturn(Optional.of(userTest));
        when(userMapper.toUserResponseDto(any(User.class))).thenReturn(responseDto);

        var result = userServiceImpl.getUserById(TEST_ID);

        assertNotNull(result);

        verify(userRepository).findById(TEST_ID);
        verify(userMapper).toUserResponseDto(userTest);
    }

    // ❌ Obtener Usuario por ID - Falla (No encontrado)
    @Test
    void getUserById_Fails_ThrowsDataNotFoundException() {
        when(userRepository.findById(TEST_ID)).thenReturn(Optional.empty());

        assertThrows(DataNotFoundException.class, () -> userServiceImpl.getUserById(TEST_ID));

        verify(userRepository).findById(TEST_ID);
        verifyNoInteractions(userMapper);
    }

    // ✅ Obtener Todos los Usuarios - Éxito
    @Test
    void getAllUsers_Success_ReturnsListOfUsers() {
        List<User> userList = List.of(userTest);
        when(userRepository.findAll()).thenReturn(userList);
        when(userMapper.toUserResponseDto(any(User.class))).thenReturn(responseDto);

        List<UserResponseDto> result = userServiceImpl.getAllUsers();

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
        assertEquals(TEST_ID, result.get(0).getId());

        verify(userRepository).findAll();
        verify(userMapper, times(userList.size())).toUserResponseDto(any(User.class));
    }

    // ✅ Actualizar Usuario - Éxito (sin cambiar DNI)
    @Test
    void update_Success_ReturnsUpdatedUser() {
        UpdateUserDTO updateDto = new UpdateUserDTO(TEST_ID, TEST_DNI, "NewName", "new@bank.com", "NewPassword");
        User updatedUserEntity = new User();
        updatedUserEntity.setId(TEST_ID);
        updatedUserEntity.setUsername("NewName");
        updatedUserEntity.setEmail("new@bank.com");
        updatedUserEntity.setPassword("NewPassword");
        updatedUserEntity.setDni(TEST_DNI);

        when(userRepository.findById(TEST_ID)).thenReturn(Optional.of(userTest));
        when(userRepository.save(any(User.class))).thenReturn(updatedUserEntity);
        when(userMapper.toUserResponseDto(any(User.class))).thenReturn(responseDto);

        // Mock para actualizar el usuario
        doAnswer(invocation -> {
            User user = invocation.getArgument(1);
            user.setDni(TEST_DNI);
            user.setUsername("NewName");
            return null;
        }).when(userMapper).updateUserFromDto(any(UpdateUserDTO.class), eq(userTest));

        UserResponseDto result = userServiceImpl.update(updateDto);

        assertNotNull(result);

        verify(userRepository).findById(TEST_ID);
        verify(userMapper).updateUserFromDto(updateDto, userTest);
        verify(userRepository, never()).existsByDni(anyString());
        verify(userRepository).save(userTest);
        verify(userMapper).toUserResponseDto(updatedUserEntity);
    }

    // ✅ Actualizar Usuario - Éxito (modificando DNI)
    @Test
    void update_Success_DniModifiedAndValidated() {
        UpdateUserDTO updateDto = new UpdateUserDTO(TEST_ID, NEW_DNI, "NewName", "new@bank.com", "NewPassword");

        when(userRepository.findById(TEST_ID)).thenReturn(Optional.of(userTest));
        when(userRepository.existsByDni(NEW_DNI)).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(userTest);
        when(userMapper.toUserResponseDto(any(User.class))).thenReturn(responseDto);

        userServiceImpl.update(updateDto);

        verify(userRepository).findById(TEST_ID);
        verify(userRepository).existsByDni(NEW_DNI);
        verify(userMapper).updateUserFromDto(updateDto, userTest);
        verify(userRepository).save(userTest);
    }

    // ❌ Actualizar Usuario - Falla (DNI duplicado)
    @Test
    void update_Fails_ThrowsDuplicatedDataExceptionForDni() {
        final String CONFLICTING_DNI = "11111111Z";
        UpdateUserDTO updateDto = new UpdateUserDTO(TEST_ID, CONFLICTING_DNI, "NewName", "new@bank.com", "NewPassword");

        when(userRepository.findById(TEST_ID)).thenReturn(Optional.of(userTest));
        when(userRepository.existsByDni(CONFLICTING_DNI)).thenReturn(true);

        assertThrows(DuplicatedDataException.class, () -> userServiceImpl.update(updateDto));

        verify(userRepository).findById(TEST_ID);
        verify(userRepository).existsByDni(CONFLICTING_DNI);
        verify(userMapper, never()).updateUserFromDto(any(), any());
        verify(userRepository, never()).save(any());
    }

    // ❌ Actualizar Usuario - Falla (Usuario no encontrado)
    @Test
    void update_Fails_ThrowsDataNotFoundException() {
        UpdateUserDTO updateDto = new UpdateUserDTO(TEST_ID, TEST_DNI, "NewName", "new@bank.com", "NewPassword");

        when(userRepository.findById(TEST_ID)).thenReturn(Optional.empty());

        assertThrows(DataNotFoundException.class, () -> userServiceImpl.update(updateDto));

        verify(userRepository).findById(TEST_ID);
        verify(userRepository, never()).save(any());
        verifyNoMoreInteractions(userMapper);
    }

    // ✅ Eliminar Usuario - Éxito
    @Test
    void delete_Success_PerformsDeletion() {
        when(userRepository.existsById(TEST_ID)).thenReturn(true);
        doNothing().when(userRepository).deleteById(TEST_ID);

        userServiceImpl.delete(TEST_ID);

        verify(userRepository).existsById(TEST_ID);
        verify(userRepository).deleteById(TEST_ID);
    }

    // ❌ Eliminar Usuario - Falla (No encontrado)
    @Test
    void delete_Fails_ThrowsDataNotFoundException() {
        when(userRepository.existsById(TEST_ID)).thenReturn(false);

        assertThrows(DataNotFoundException.class, () -> userServiceImpl.delete(TEST_ID));

        verify(userRepository).existsById(TEST_ID);
        verify(userRepository, never()).deleteById(any());
    }
}

