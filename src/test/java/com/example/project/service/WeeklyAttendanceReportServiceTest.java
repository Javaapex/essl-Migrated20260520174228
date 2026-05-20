package com.example.project.service;

import com.example.project.model.AttendanceRecord;
import com.example.project.model.AttendanceSoapData;
import com.example.project.soap.SoapClient;
import com.example.project.soap.SoapParser;
import jakarta.xml.soap.SOAPMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WeeklyAttendanceReportServiceTest {

    @Mock
    private AttendanceService attendanceService;

    @Mock
    private SoapClient soapClient;

    @Mock
    private EmailService emailService;

    @Mock
    private SOAPMessage soapMessage;

    private WeeklyAttendanceReportService service;

    @BeforeEach
    void setUp() {
        service = new WeeklyAttendanceReportService(attendanceService, soapClient, emailService);
    }

    // -------------------------------------------------------------------------
    // buildCurrentWeekReport
    // -------------------------------------------------------------------------

    @Test
    void buildCurrentWeekReport_returnsHtmlContainingTableAndSummary() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);

        when(soapClient.callSoap(monday.toString(), sunday.toString())).thenReturn(soapMessage);

        try (MockedStatic<SoapParser> parserMock = mockStatic(SoapParser.class)) {
            parserMock.when(() -> SoapParser.parse(soapMessage)).thenReturn(Collections.emptyList());
            when(attendanceService.processSoapData(anyList())).thenReturn(Collections.emptyList());

            String html = service.buildCurrentWeekReport();

            assertNotNull(html);
            assertTrue(html.contains("<table"));
            assertTrue(html.contains("Weekly Attendance Report"));
            assertTrue(html.contains("Total Employees: 0"));
            assertTrue(html.contains("Dear Team"));
        }
    }

    @Test
    void buildCurrentWeekReport_callsSoapWithCorrectMondayAndSunday() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);

        when(soapClient.callSoap(monday.toString(), sunday.toString())).thenReturn(soapMessage);

        try (MockedStatic<SoapParser> parserMock = mockStatic(SoapParser.class)) {
            parserMock.when(() -> SoapParser.parse(soapMessage)).thenReturn(Collections.emptyList());
            when(attendanceService.processSoapData(anyList())).thenReturn(Collections.emptyList());

            service.buildCurrentWeekReport();

            verify(soapClient).callSoap(monday.toString(), sunday.toString());
        }
    }

    @Test
    void buildCurrentWeekReport_propagatesExceptionFromSoapClient() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);

        when(soapClient.callSoap(monday.toString(), sunday.toString()))
                .thenThrow(new RuntimeException("SOAP connection failed"));

        assertThrows(RuntimeException.class, () -> service.buildCurrentWeekReport());
    }

    // -------------------------------------------------------------------------
    // buildWeeklyReportHtml – empty records
    // -------------------------------------------------------------------------

    @Test
    void buildWeeklyReportHtml_emptyRecords_htmlContainsZeroEmployees() throws Exception {
        LocalDate monday = LocalDate.of(2024, 1, 1);
        LocalDate sunday = LocalDate.of(2024, 1, 7);

        when(soapClient.callSoap(monday.toString(), sunday.toString())).thenReturn(soapMessage);

        try (MockedStatic<SoapParser> parserMock = mockStatic(SoapParser.class)) {
            parserMock.when(() -> SoapParser.parse(soapMessage)).thenReturn(Collections.emptyList());
            when(attendanceService.processSoapData(anyList())).thenReturn(Collections.emptyList());

            String html = service.buildWeeklyReportHtml(monday, sunday);

            assertTrue(html.contains("Total Employees: 0"));
            assertTrue(html.contains("0 Employees (Less than 25 hrs)"));
            assertTrue(html.contains("0 Employees (between 25 to 35 hrs)"));
            assertTrue(html.contains("0 Employees (Worked on weekend)"));
        }
    }

    @Test
    void buildWeeklyReportHtml_emptyRecords_htmlContainsSevenDateColumns() throws Exception {
        LocalDate monday = LocalDate.of(2024, 1, 1);
        LocalDate sunday = LocalDate.of(2024, 1, 7);

        when(soapClient.call