package kz.lab.bank.prio;

import org.junit.jupiter.api.ClassDescriptor;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.ClassOrdererContext;

import java.util.Comparator;

/** Runs test classes that contain the most "fault-finding" tests first. */
public class FaultHistoryClassOrderer implements ClassOrderer {
    @Override
    public void orderClasses(ClassOrdererContext context) {
        context.getClassDescriptors().sort(Comparator
                .comparingInt((ClassDescriptor c) -> -FaultHistory.classScore(c.getTestClass().getName()))
                .thenComparing(c -> c.getTestClass().getName()));
    }
}
