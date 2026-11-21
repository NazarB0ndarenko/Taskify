package lt.viko.bondarenko.service.serviceimpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodeVerificationServiceImpTest {

    private static final String EMAIL = "ann@x.lt";
    private static final String KEY = "VERIFY_" + EMAIL;

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private ValueOperations<String, String> values;

    @InjectMocks
    private CodeVerificationServiceImp service;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void storedCodesExpireAfterFiveMinutes() {
        service.storeCode(EMAIL, "123456");

        verify(values).set(KEY, "123456", 5, TimeUnit.MINUTES);
    }

    @Test
    void matchingCode_verifiesAndIsConsumed() {
        when(values.get(KEY)).thenReturn("123456");

        assertThat(service.verifyCode(EMAIL, "123456")).isTrue();
        verify(redis).delete(KEY);
    }

    @Test
    void wrongCode_failsAndStaysUsable() {
        when(values.get(KEY)).thenReturn("123456");

        assertThat(service.verifyCode(EMAIL, "654321")).isFalse();
        verify(redis, never()).delete(anyString());
    }

    @Test
    void expiredOrNeverRequestedCode_fails() {
        when(values.get(KEY)).thenReturn(null);

        assertThat(service.verifyCode(EMAIL, "123456")).isFalse();
    }
}
