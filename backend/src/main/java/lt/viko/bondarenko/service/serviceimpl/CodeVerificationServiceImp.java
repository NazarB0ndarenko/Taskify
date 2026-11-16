package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.service.CodeVerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeVerificationServiceImp implements CodeVerificationService {

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void storeCode(String email, String code) {
        log.info("Storing verification code for email: {}", email);
        stringRedisTemplate.opsForValue().set("VERIFY_" + email, code, 5, TimeUnit.MINUTES);
    }

    @Override
    public boolean verifyCode(String email, String code) {
        log.info("Verifying verification code for email: {}", email);
        String key = "VERIFY_" + email;
        String storedCode = stringRedisTemplate.opsForValue().get(key);

        // a missing code means it was never requested or has expired (5 minute TTL)
        boolean matches = storedCode != null && storedCode.equals(code);
        if (matches)
            stringRedisTemplate.delete(key);
        return matches;
    }
}
