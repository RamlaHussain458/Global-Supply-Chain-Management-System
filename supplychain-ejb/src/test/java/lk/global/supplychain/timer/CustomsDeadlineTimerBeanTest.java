package lk.global.supplychain.timer;

import jakarta.ejb.Timer;
import jakarta.ejb.TimerConfig;
import jakarta.ejb.TimerService;
import jakarta.persistence.EntityManager;
import lk.global.supplychain.entity.Alert;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomsDeadlineTimerBeanTest {

    @Mock TimerService timerService;
    @Mock EntityManager em;

    private CustomsDeadlineTimerBean newBean() {
        CustomsDeadlineTimerBean bean = new CustomsDeadlineTimerBean();
        setField(bean, "timerService", timerService);
        setField(bean, "em", em);
        return bean;
    }

    @Test
    void scheduleReminder_firesExactly24HoursBeforeDeadline() {
        Instant deadline = Instant.parse("2026-09-10T12:00:00Z");
        newBean().scheduleReminder(7L, deadline);

        ArgumentCaptor<Date> dateCaptor = ArgumentCaptor.forClass(Date.class);
        ArgumentCaptor<TimerConfig> configCaptor = ArgumentCaptor.forClass(TimerConfig.class);
        verify(timerService).createSingleActionTimer(dateCaptor.capture(), configCaptor.capture());

        Instant expectedFireAt = deadline.minusSeconds(86400);
        assertEquals(expectedFireAt, dateCaptor.getValue().toInstant());
        assertTrue(configCaptor.getValue().isPersistent(), "reminder timers must survive a server restart");

        TimerInfo info = (TimerInfo) configCaptor.getValue().getInfo();
        assertEquals("CUSTOMS_REMINDER", info.getTaskType());
        assertEquals(7L, info.getEntityId());
    }

    @Test
    void onReminder_persistsAlertForTheCorrectShipment() {
        Timer timer = mock(Timer.class);
        when(timer.getInfo()).thenReturn(new TimerInfo("CUSTOMS_REMINDER", 55L));

        newBean().onReminder(timer);

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(em).persist(captor.capture());
        assertEquals("CUSTOMS_DEADLINE_APPROACHING", captor.getValue().getAlertType());
        assertEquals(55L, captor.getValue().getEntityId());
    }

    @Test
    void cancelReminder_onlyCancelsTheMatchingShipmentsTimer() {
        Timer matching = mock(Timer.class);
        when(matching.getInfo()).thenReturn(new TimerInfo("CUSTOMS_REMINDER", 1L));

        Timer wrongShipment = mock(Timer.class);
        when(wrongShipment.getInfo()).thenReturn(new TimerInfo("CUSTOMS_REMINDER", 2L));

        Timer wrongTaskType = mock(Timer.class);
        when(wrongTaskType.getInfo()).thenReturn(new TimerInfo("SOME_OTHER_TASK", 1L));

        when(timerService.getAllTimers()).thenReturn(new java.util.HashSet<>(List.of(matching, wrongShipment, wrongTaskType)));

        newBean().cancelReminder(1L);

        verify(matching).cancel();
        verify(wrongShipment, never()).cancel();
        verify(wrongTaskType, never()).cancel();
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
