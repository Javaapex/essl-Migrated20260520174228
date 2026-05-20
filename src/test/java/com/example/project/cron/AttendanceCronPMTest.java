package com.example.project.cron;

import com.example.project.controller.AttendanceController;
import com.example.project.service.WeeklyAttendanceReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AttendanceCronPMTest {

    @Mock
    private WeeklyAttendanceReportService weeklyReportService;

    @Mock
    private AttendanceController attendanceController;

    @InjectMocks
    private AttendanceCronPM attendanceCronPM;

    @BeforeEach
    void setUp() {
        // InjectMocks handles initialization
    }

    // ===================== sendDailyEmail tests =====================

    @Test
    void sendDailyEmail_shouldCallAttendanceControllerWithCronSource() throws Exception {
        // Act
        attendanceCronPM.sendDailyEmail();

        // Assert
        verify(attendanceController, times(1))
                .sendAttendanceEmailHtml(null, null, null, "Cron");
    }

    @Test
    void sendDailyEmail_shouldPassNullForFirstThreeParams() throws Exception {
        // Arrange
        ArgumentCaptor<String> param1Captor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> param2Captor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> param3Captor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> sourceCaptor = ArgumentCaptor.forClass(String.class);

        // Act
        attendanceCronPM.sendDailyEmail();

        // Assert
        verify(attendanceController).sendAttendanceEmailHtml(
                param1Captor.capture(),
                param2Captor.capture(),
                param3Captor.capture(),
                sourceCaptor.capture()
        );

        assertNull(param1Captor.getValue());
        assertNull(param2Captor.getValue());
        assertNull(param3Captor.getValue());
        assertEquals("Cron", sourceCaptor.getValue());
    }

    @Test
    void sendDailyEmail_shouldNotThrowWhenControllerThrowsException() throws Exception {
        // Arrange
        doThrow(new RuntimeException("Controller error"))
                .when(attendanceController)
                .sendAttendanceEmailHtml(any(), any(), any(), any());

        // Act & Assert - should not propagate exception
        assertDoesNotThrow(() -> attendanceCronPM.sendDailyEmail());

        verify(attendanceController, times(1))
                .sendAttendanceEmailHtml(null, null, null, "Cron");
    }

    @Test
    void sendDailyEmail_shouldHandleCheckedExceptionFromController() throws Exception {
        // Arrange
        doThrow(new IllegalStateException("Checked-like error"))
                .when(attendanceController)
                .sendAttendanceEmailHtml(any(), any(), any(), any());

        // Act & Assert
        assertDoesNotThrow(() -> attendanceCronPM.sendDailyEmail());
    }

    @Test
    void sendDailyEmail_shouldCallControllerExactlyOnce() throws Exception {
        // Act
        attendanceCronPM.sendDailyEmail();

        // Assert
        verify(attendanceController, times(1))
                .sendAttendanceEmailHtml(any(), any(), any(), eq("Cron"));
        verifyNoMoreInteractions(attendanceController);
    }

    // ===================== sendWeeklyEmail tests =====================

    @Test
    void sendWeeklyEmail_shouldCallWeeklyReportServiceToGetWeekStart() {
        // Arrange
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(java.time.DayOfWeek.MONDAY);
        when(weeklyReportService.getWeekStartMonday(any(LocalDate.class))).thenReturn(monday);

        // Act
        attendanceCronPM.sendWeeklyEmail();

        // Assert
        verify(weeklyReportService, times(1)).getWeekStartMonday(any(LocalDate.class));
    }

    @Test
    void sendWeeklyEmail_shouldCallControllerWithPreviousMondayAndCronSource() throws Exception {
        // Arrange
        LocalDate fixedToday = LocalDate.of(2024, 1, 15); // A Monday
        LocalDate currentMonday = LocalDate.of(2024, 1, 15);
        LocalDate previousMonday = LocalDate.of(2024, 1, 8);

        when(weeklyReportService.getWeekStartMonday(any(LocalDate.class))).thenReturn(currentMonday);

        // Act
        attendanceCronPM.sendWeeklyEmail();

        // Assert
        ArgumentCaptor<String> dateCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> sourceCaptor = ArgumentCaptor.forClass(String.class);

        verify(attendanceController, times(1))
                .sendWeeklyAttendanceEmailHtml(dateCaptor.capture(), sourceCaptor.capture());

        assertEquals(previousMonday.toString(), dateCaptor.getValue());
        assertEquals("Cron", sourceCaptor.getValue());
    }

    @Test
    void sendWeeklyEmail_shouldComputePreviousMondayCorrect