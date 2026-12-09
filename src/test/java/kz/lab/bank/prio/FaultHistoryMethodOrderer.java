package kz.lab.bank.prio;

import org.junit.jupiter.api.MethodDescriptor;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.MethodOrdererContext;

import java.util.Comparator;

/** Runs test methods with the highest fault-detection history first. */
public class FaultHistoryMethodOrderer implements MethodOrderer {
    @Override
    public void orderMethods(MethodOrdererContext context) {
        String cls = context.getTestClass().getName();
        context.getMethodDescriptors().sort(Comparator
                .comparingInt((MethodDescriptor m) -> -FaultHistory.score(cls, m.getMethod().getName()))
                .thenComparing(m -> m.getMethod().getName()));
    }
}
