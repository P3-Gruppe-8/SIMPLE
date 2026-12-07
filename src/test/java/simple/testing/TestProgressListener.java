package simple.testing;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

public class TestProgressListener implements TestExecutionListener {

    private final AtomicInteger currentTest = new AtomicInteger(0);
    private long totalTests;

    // Count all tests before execution begins.
    @Override
    public void testPlanExecutionStarted(TestPlan testPlan) {
        currentTest.set(0);
        totalTests = testPlan.countTestIdentifiers(TestIdentifier::isTest);
    }

    // Print test progress before each test.
    @Override
    public void executionStarted(TestIdentifier testIdentifier) {

        if (!testIdentifier.isTest()) {
            return;
        }

        String testName = testIdentifier.getDisplayName();

        if (testIdentifier.getSource().orElse(null) instanceof MethodSource source) {
            String className = source.getJavaClass().getSimpleName();
            testName = className + "." + testName;
        }

        System.out.printf("%n[%d/%d] RUNNING TEST: %s%n",
                currentTest.incrementAndGet(),
                totalTests,
                testName);
        System.out.println();
    }
}