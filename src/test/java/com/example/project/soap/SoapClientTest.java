package com.example.project.soap;

import jakarta.xml.soap.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SoapClientTest {

    private SoapClient soapClient;

    private SOAPConnectionFactory mockConnectionFactory;
    private SOAPConnection mockConnection;
    private SOAPMessage mockResponse;

    @BeforeEach
    void setUp() throws Exception {
        soapClient = new SoapClient();
        mockConnectionFactory = mock(SOAPConnectionFactory.class);
        mockConnection = mock(SOAPConnection.class);
        mockResponse = mock(SOAPMessage.class);
    }

    @Test
    void testCallSoap_returnsResponseFromConnection() throws Exception {
        try (MockedStatic<SOAPConnectionFactory> factoryStatic = mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockConnectionFactory);
            when(mockConnectionFactory.createConnection()).thenReturn(mockConnection);
            when(mockConnection.call(any(SOAPMessage.class), any())).thenReturn(mockResponse);
            doNothing().when(mockResponse).writeTo(any());

            SOAPMessage result = soapClient.callSoap("2024-01-01", "2024-01-31");

            assertNotNull(result);
            assertSame(mockResponse, result);
        }
    }

    @Test
    void testCallSoap_callsConnectionWithCorrectUrl() throws Exception {
        try (MockedStatic<SOAPConnectionFactory> factoryStatic = mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockConnectionFactory);
            when(mockConnectionFactory.createConnection()).thenReturn(mockConnection);
            when(mockConnection.call(any(SOAPMessage.class), any())).thenReturn(mockResponse);
            doNothing().when(mockResponse).writeTo(any());

            soapClient.callSoap("2024-01-01", "2024-01-31");

            ArgumentCaptor<Object> urlCaptor = ArgumentCaptor.forClass(Object.class);
            verify(mockConnection).call(any(SOAPMessage.class), urlCaptor.capture());
            assertEquals("http://192.168.0.100:90/iclock/WebAPIService.asmx", urlCaptor.getValue());
        }
    }

    @Test
    void testCallSoap_throwsExceptionWhenConnectionFails() throws Exception {
        try (MockedStatic<SOAPConnectionFactory> factoryStatic = mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockConnectionFactory);
            when(mockConnectionFactory.createConnection()).thenReturn(mockConnection);
            when(mockConnection.call(any(SOAPMessage.class), any())).thenThrow(new SOAPException("Connection refused"));

            assertThrows(SOAPException.class, () -> soapClient.callSoap("2024-01-01", "2024-01-31"));
        }
    }

    @Test
    void testCallSoap_throwsExceptionWhenFactoryCreationFails() throws Exception {
        try (MockedStatic<SOAPConnectionFactory> factoryStatic = mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenThrow(new SOAPException("Factory error"));

            assertThrows(SOAPException.class, () -> soapClient.callSoap("2024-01-01", "2024-01-31"));
        }
    }

    @Test
    void testCallSoap_requestContainsFromDateWithTimeSuffix() throws Exception {
        try (MockedStatic<SOAPConnectionFactory> factoryStatic = mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockConnectionFactory);
            when(mockConnectionFactory.createConnection()).thenReturn(mockConnection);

            ArgumentCaptor<SOAPMessage> requestCaptor = ArgumentCaptor.forClass(SOAPMessage.class);
            when(mockConnection.call(requestCaptor.capture(), any())).thenReturn(mockResponse);
            doNothing().when(mockResponse).writeTo(any());

            soapClient.callSoap("2024-01-01", "2024-01-31");

            SOAPMessage capturedRequest = requestCaptor.getValue();
            assertNotNull(capturedRequest);

            SOAPBody body = capturedRequest.getSOAPBody();
            assertNotNull(body);

            String bodyContent = body.getTextContent();
            assertTrue(bodyContent.contains("2024-01-01 00:00:00"), "FromDateTime should contain date with 00:00:00");
        }
    }

    @Test
    void testCallSoap_requestContainsToDateWithTimeSuffix() throws Exception {
        try (MockedStatic<SOAPConnectionFactory> factoryStatic = mockStatic(SOAPConnectionFactory.class)) {
            factoryStatic.when(SOAPConnectionFactory::newInstance).thenReturn(mockConnectionFactory);
            when(mockConnectionFactory.createConnection()).thenReturn(mockConnection);

            ArgumentCaptor<SOAPMessage> requestCaptor = ArgumentCaptor.forClass(SOAPMessage.class);
            when(mockConnection.call(requestCaptor.capture(), any())).thenReturn(mockResponse);
            doNothing().when(mockResponse).writeTo(any());