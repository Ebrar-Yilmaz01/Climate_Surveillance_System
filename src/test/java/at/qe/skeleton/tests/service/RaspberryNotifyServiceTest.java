package at.qe.skeleton.tests.service;

import at.qe.skeleton.dtos.RaspberryHintDTO;
import at.qe.skeleton.services.RaspberryNotifyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RaspberryNotifyService}.
 * Tests cover all notify endpoints, URL normalization, and exception translation.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RaspberryNotifyServiceTest {

    @Mock
    private RestClient.Builder restClientBuilder;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private RestClient.RequestBodySpec requestBodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private RaspberryNotifyService service;

    @BeforeEach
    void setUp() {
        when(restClientBuilder.build()).thenReturn(restClient);
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(org.mockito.ArgumentMatchers.any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(ResponseEntity.accepted().build());
        service = new RaspberryNotifyService(restClientBuilder);
    }

    @Test
    void notifyMethodsPostToExpectedPathsAndNormalizeBaseUrl() {
        service.notifyThresholds("http://pi/");
        service.notifyOccupancy("http://pi");
        service.notifySensorStations("http://pi");
        service.notifyConfig("http://pi");
        service.notifyFull("http://pi");
        service.notifyHint("http://pi", new RaspberryHintDTO("S", "R", "C", "T", null, null));

        verify(requestBodyUriSpec).uri("http://pi/notify/thresholds");
        verify(requestBodyUriSpec).uri("http://pi/notify/occupancy");
        verify(requestBodyUriSpec).uri("http://pi/notify/sensor-stations");
        verify(requestBodyUriSpec).uri("http://pi/notify/config");
        verify(requestBodyUriSpec).uri("http://pi/notify/full");
        verify(requestBodyUriSpec).uri("http://pi/notify/hint");
    }

    @Test
    void notifyMethodsTranslateRestClientResponseExceptionToBadGateway() {
        RestClientResponseException clientException = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "not found",
            null,
            null,
            null
        );
        when(responseSpec.toBodilessEntity()).thenThrow(clientException);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.notifyConfig("http://pi"));

        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatusCode());
    }

    @Test
    void notifyMethodsTranslateIllegalArgumentExceptionToBadRequest() {
        when(restClient.post()).thenThrow(new IllegalArgumentException("bad url"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.notifyOccupancy("invalid"));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}



