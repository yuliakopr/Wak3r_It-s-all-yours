package com.wak3r.app;

import org.junit.Test;
import static org.junit.Assert.*;

import com.wak3r.app.domain.usecases.SendSmsUseCase;
import com.wak3r.app.domain.SmsSendException;
import com.wak3r.app.domain.interfaces.SmsSender;

/**
 * Unit tests for SendSmsUseCase.
 * Covers valid and invalid paths, no Android dependencies.
 */
public class SendSmsUseCaseTest {

    @Test
    public void sends_ON_with_PIN_to_configured_number() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");

        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOnPi();

        assertEquals(1, spy.getSent().size());
        assertEquals("+43664000111", spy.getSent().get(0).phone);
        assertEquals("on abc123", spy.getSent().get(0).text);
    }

    @Test
    public void sends_OFF_with_PIN_to_configured_number() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");

        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOffPi();

        assertEquals(1, spy.getSent().size());
        assertEquals("+43664000111", spy.getSent().get(0).phone);
        assertEquals("off abc123", spy.getSent().get(0).text);
    }

    @Test
    public void fails_when_message_empty_and_does_not_call_sender() {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);

        try {
            uc.sendCommand(""); // empty
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        } catch (SmsSendException notExpected) {
            fail("Did not expect SmsSendException here: " + notExpected.getMessage());
        }

        assertTrue(spy.getSent().isEmpty());
    }

    @Test
    public void fails_when_message_blank_and_does_not_call_sender() {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);

        try {
            uc.sendCommand("   "); // blanks only
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        } catch (SmsSendException notExpected) {
            fail("Did not expect SmsSendException here: " + notExpected.getMessage());
        }

        assertTrue(spy.getSent().isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void fails_when_phone_missing_turnOnPi() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig(); // no phone
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOnPi();
    }

    @Test(expected = IllegalArgumentException.class)
    public void fails_when_phone_missing_turnOffPi() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig(); // no phone
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOffPi();
    }

    @Test(expected = IllegalArgumentException.class)
    public void fails_when_pin_missing_turnOnPi() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig(); // no PIN
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOnPi();
    }

    @Test(expected = IllegalArgumentException.class)
    public void fails_when_pin_missing_turnOffPi() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig(); // no PIN
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOffPi();
    }

    @Test(expected = IllegalArgumentException.class)
    public void fails_when_pin_blank() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("   "); // blank PIN
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOnPi();
    }

    @Test
    public void propagates_when_sender_rejects_too_long_message() {
        // Simulate AndroidSmsSender rejecting >160 chars
        SmsSender lengthChecking = (p, m) -> {
            if (m != null && m.length() > 160) {
                throw new IllegalArgumentException("Message must fit a single SMS segment");
            }
        };

        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(lengthChecking, phoneCfg, pinCfg, cmdCfg);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 161; i++) sb.append('A');
        String tooLong = sb.toString();

        try {
            uc.sendCommand(tooLong);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok → propagated from sender
        } catch (SmsSendException notExpected) {
            fail("Did not expect SmsSendException here: " + notExpected.getMessage());
        }
    }

    @Test
    public void appends_PIN_to_command() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("test123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);

        uc.sendCommand("on");

        assertEquals(1, spy.getSent().size());
        assertEquals("on test123", spy.getSent().get(0).text);
    }

    @Test
    public void propagates_SmsSendException() {
        SmsSender failing = (p, m) -> { throw new SmsSendException("boom"); };
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("on", "off");
        SendSmsUseCase uc = new SendSmsUseCase(failing, phoneCfg, pinCfg, cmdCfg);

        try {
            uc.turnOnPi();
            fail("Expected SmsSendException");
        } catch (SmsSendException expected) {
            // ok
        }
    }

    @Test
    public void uses_command_from_config_for_turnOnPi() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("power_on", "power_off");

        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOnPi();

        assertEquals(1, spy.getSent().size());
        assertEquals("power_on abc123", spy.getSent().get(0).text);
    }

    @Test
    public void uses_command_from_config_for_turnOffPi() throws Exception {
        CapturingSmsSender spy = new CapturingSmsSender();
        FakePhoneConfig phoneCfg = new FakePhoneConfig();
        phoneCfg.setPhone("+43664000111");
        FakePinConfig pinCfg = new FakePinConfig();
        pinCfg.setPin("abc123");
        FakeCommandConfig cmdCfg = new FakeCommandConfig("power_on", "power_off");

        SendSmsUseCase uc = new SendSmsUseCase(spy, phoneCfg, pinCfg, cmdCfg);
        uc.turnOffPi();

        assertEquals(1, spy.getSent().size());
        assertEquals("power_off abc123", spy.getSent().get(0).text);
    }
}