package com.spendsmart.recurring.service;

import com.spendsmart.recurring.dto.DueDateReminderRequest;
import com.spendsmart.recurring.entity.DueDateReminder;
import com.spendsmart.recurring.exception.RecurringException;
import com.spendsmart.recurring.repository.DueDateReminderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DueDateReminderServiceImplTest {

    @Mock
    private DueDateReminderRepository dueDateReminderRepository;

    @InjectMocks
    private DueDateReminderServiceImpl dueDateReminderService;

    private final String USER_EMAIL = "test@example.com";
    private DueDateReminderRequest validRequest;
    private DueDateReminder sampleReminder;

    @BeforeEach
    void setUp() {
        validRequest = new DueDateReminderRequest();
        validRequest.setTitle("Rent Payment");
        validRequest.setMessage("Don't forget to pay rent");
        validRequest.setTargetType("EXPENSE");
        validRequest.setDueDate("2024-05-01");
        validRequest.setReminderDate("2024-04-30");

        sampleReminder = new DueDateReminder();
        sampleReminder.setId(1L);
        sampleReminder.setUserEmail(USER_EMAIL);
        sampleReminder.setTitle("Rent Payment");
        sampleReminder.setSentCount(0);
        sampleReminder.setIsActive(true);
        sampleReminder.setStatus("PENDING");
    }

    @Test
    void givenValidRequest_whenAddDueDateReminder_thenSuccess() {
        when(dueDateReminderRepository.save(any(DueDateReminder.class))).thenReturn(sampleReminder);

        DueDateReminder result = dueDateReminderService.addDueDateReminder(USER_EMAIL, validRequest);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUserEmail()).isEqualTo(USER_EMAIL);
        verify(dueDateReminderRepository).save(any(DueDateReminder.class));
    }

    @Test
    void givenUserEmail_whenGetDueDateReminders_thenReturnsList() {
        when(dueDateReminderRepository.findByUserEmail(USER_EMAIL)).thenReturn(Arrays.asList(sampleReminder));

        List<DueDateReminder> result = dueDateReminderService.getDueDateReminders(USER_EMAIL);

        assertThat(result).hasSize(1);
        verify(dueDateReminderRepository).findByUserEmail(USER_EMAIL);
    }

    @Test
    void givenUserEmail_whenGetActiveDueDateReminders_thenReturnsList() {
        when(dueDateReminderRepository.findByUserEmailAndIsActive(USER_EMAIL, true)).thenReturn(Arrays.asList(sampleReminder));

        List<DueDateReminder> result = dueDateReminderService.getActiveDueDateReminders(USER_EMAIL);

        assertThat(result).hasSize(1);
        verify(dueDateReminderRepository).findByUserEmailAndIsActive(USER_EMAIL, true);
    }

    @Test
    void givenValidId_whenDeleteDueDateReminder_thenSuccess() {
        when(dueDateReminderRepository.findById(1L)).thenReturn(Optional.of(sampleReminder));

        dueDateReminderService.deleteDueDateReminder(1L, USER_EMAIL);

        verify(dueDateReminderRepository).delete(sampleReminder);
    }

    @Test
    void givenNonExistentId_whenDeleteDueDateReminder_thenThrowsException() {
        when(dueDateReminderRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dueDateReminderService.deleteDueDateReminder(1L, USER_EMAIL))
                .isInstanceOf(RecurringException.class)
                .hasMessageContaining("Due date reminder not found");
    }

    @Test
    void givenUnauthorizedUser_whenDeleteDueDateReminder_thenThrowsException() {
        sampleReminder.setUserEmail("other@example.com");
        when(dueDateReminderRepository.findById(1L)).thenReturn(Optional.of(sampleReminder));

        assertThatThrownBy(() -> dueDateReminderService.deleteDueDateReminder(1L, USER_EMAIL))
                .isInstanceOf(RecurringException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    void whenGetAllDueDateReminders_thenReturnsList() {
        when(dueDateReminderRepository.findAll()).thenReturn(Arrays.asList(sampleReminder));

        List<DueDateReminder> result = dueDateReminderService.getAllDueDateReminders();

        assertThat(result).hasSize(1);
        verify(dueDateReminderRepository).findAll();
    }

    @Test
    void whenGetDueDateReminderCount_thenReturnsCount() {
        when(dueDateReminderRepository.count()).thenReturn(5L);

        long result = dueDateReminderService.getDueDateReminderCount();

        assertThat(result).isEqualTo(5L);
        verify(dueDateReminderRepository).count();
    }

    @Test
    void givenValidId_whenToggleDueDateReminder_thenTogglesActiveStatus() {
        when(dueDateReminderRepository.findById(1L)).thenReturn(Optional.of(sampleReminder));
        when(dueDateReminderRepository.save(any(DueDateReminder.class))).thenReturn(sampleReminder);

        DueDateReminder result = dueDateReminderService.toggleDueDateReminder(1L, USER_EMAIL);

        assertThat(result.getIsActive()).isFalse(); // true -> false
        verify(dueDateReminderRepository).save(sampleReminder);
    }

    @Test
    void givenValidType_whenGetDueDateRemindersByType_thenReturnsList() {
        when(dueDateReminderRepository.findByUserEmailAndTargetType(USER_EMAIL, "EXPENSE")).thenReturn(Arrays.asList(sampleReminder));

        List<DueDateReminder> result = dueDateReminderService.getDueDateRemindersByType(USER_EMAIL, "EXPENSE");

        assertThat(result).hasSize(1);
        verify(dueDateReminderRepository).findByUserEmailAndTargetType(USER_EMAIL, "EXPENSE");
    }

    @Test
    void whenGetPendingReminders_thenReturnsList() {
        when(dueDateReminderRepository.findByStatus("PENDING")).thenReturn(Arrays.asList(sampleReminder));

        List<DueDateReminder> result = dueDateReminderService.getPendingReminders();

        assertThat(result).hasSize(1);
        verify(dueDateReminderRepository).findByStatus("PENDING");
    }

    @Test
    void givenValidId_whenMarkReminderAsSent_thenUpdatesStatus() {
        when(dueDateReminderRepository.findById(1L)).thenReturn(Optional.of(sampleReminder));
        when(dueDateReminderRepository.save(any(DueDateReminder.class))).thenReturn(sampleReminder);

        DueDateReminder result = dueDateReminderService.markReminderAsSent(1L);

        assertThat(result.getStatus()).isEqualTo("SENT");
        assertThat(result.getSentCount()).isEqualTo(1);
        verify(dueDateReminderRepository).save(sampleReminder);
    }

    @Test
    void givenValidId_whenMarkReminderAsFailed_thenUpdatesStatus() {
        when(dueDateReminderRepository.findById(1L)).thenReturn(Optional.of(sampleReminder));

        dueDateReminderService.markReminderAsFailed(1L);

        assertThat(sampleReminder.getStatus()).isEqualTo("FAILED");
        verify(dueDateReminderRepository).save(sampleReminder);
    }

    @Test
    void givenCutoffDate_whenGetExpiredReminders_thenReturnsList() {
        when(dueDateReminderRepository.findByReminderDateBeforeAndStatusNot(anyString(), anyString())).thenReturn(Arrays.asList(sampleReminder));

        List<DueDateReminder> result = dueDateReminderService.getExpiredReminders("2024-05-01");

        assertThat(result).hasSize(1);
        verify(dueDateReminderRepository).findByReminderDateBeforeAndStatusNot("2024-05-01", "EXPIRED");
    }

    @Test
    void givenValidId_whenMarkReminderAsExpired_thenUpdatesStatus() {
        when(dueDateReminderRepository.findById(1L)).thenReturn(Optional.of(sampleReminder));

        dueDateReminderService.markReminderAsExpired(1L);

        assertThat(sampleReminder.getStatus()).isEqualTo("EXPIRED");
        verify(dueDateReminderRepository).save(sampleReminder);
    }

    @Test
    void givenReminder_whenUpdateReminderSchedule_thenSaves() {
        dueDateReminderService.updateReminderSchedule(sampleReminder);
        verify(dueDateReminderRepository).save(sampleReminder);
    }
}
