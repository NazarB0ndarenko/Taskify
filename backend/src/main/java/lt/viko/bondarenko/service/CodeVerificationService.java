package lt.viko.bondarenko.service;


public interface CodeVerificationService {
    void storeCode(String email, String code);

    /** Checks a code; a matching code is consumed, so it cannot be used again. */
    boolean verifyCode(String email, String code);
}
