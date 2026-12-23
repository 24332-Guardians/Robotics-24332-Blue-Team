package org.firstinspires.ftc.teamcode.testingNewCode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.VoltageSensor;

@TeleOp(name = "Flywheel Tuner", group = "Test")
public class FlywheelTuner extends OpMode {

    private static final double TICKS_PER_REV = 28.0;
    private static final double LOW_RPM = 1000;
    private static final double HIGH_RPM = 1400;
    private static final double[] STEPS = {10, 1, 0.1};

    private DcMotorEx flywheel;
    private VoltageSensor battery;

    private double p = 0;
    private double f = 0;
    private int stepIndex = 1;
    private double targetRpm = LOW_RPM;

    private boolean running = false;
    private boolean measuring = false;
    private boolean reachedSpeed = false;
    private double maxVelocity = 0;
    private double lowestRpm = 0;
    private double highestRpm = 0;

    private boolean lastX, lastY, lastBumper, lastUp, lastDown, lastLeft, lastRight;

    @Override
    public void init() {
        flywheel = hardwareMap.get(DcMotorEx.class, "Flywheel");
        battery = hardwareMap.voltageSensor.iterator().next();
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        stopFlywheel();
    }

    @Override
    public void loop() {
        double velocity = flywheel.getVelocity();
        double rpm = velocity * 60 / TICKS_PER_REV;

        if (gamepad1.b) {
            stopFlywheel();
        } else if (gamepad1.a) {
            measureMaxSpeed(velocity);
        } else {
            if (measuring) {
                stopFlywheel();
            }
            if (gamepad1.x && !lastX) {
                startFlywheel(LOW_RPM);
            }
            if (gamepad1.y && !lastY) {
                startFlywheel(HIGH_RPM);
            }
        }

        adjustGains();
        trackSpeed(rpm);

        lastX = gamepad1.x;
        lastY = gamepad1.y;

        telemetry.addLine("Hold A = measure max speed   B = stop");
        telemetry.addLine("X = low speed   Y = high speed");
        telemetry.addLine("Dpad up/down = P   left/right = F   RB = step");
        telemetry.addData("P", "%.1f", p);
        telemetry.addData("F", "%.1f", f);
        telemetry.addData("Step", "%.1f", STEPS[stepIndex]);
        telemetry.addData("Target RPM", "%.0f", running ? targetRpm : 0);
        telemetry.addData("Actual RPM", "%.0f", rpm);
        telemetry.addData("Error RPM", "%.0f", running ? targetRpm - rpm : 0);
        telemetry.addData("Lowest / highest RPM", "%.0f / %.0f", lowestRpm, highestRpm);
        telemetry.addData("Max ticks/s", "%.0f", maxVelocity);
        telemetry.addData("Suggested F", "%.1f", maxVelocity > 0 ? 32767 / maxVelocity : 0);
        telemetry.addData("Battery (V)", "%.2f", battery.getVoltage());
        if (measuring && velocity < -100) {
            telemetry.addLine("ENCODER IS BACKWARDS: fix this before tuning");
        }
    }

    private void measureMaxSpeed(double velocity) {
        if (!measuring) {
            measuring = true;
            running = false;
            maxVelocity = 0;
            flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            flywheel.setPower(1);
        }
        maxVelocity = Math.max(maxVelocity, velocity);
    }

    private void startFlywheel(double rpm) {
        targetRpm = rpm;
        running = true;
        resetTracking();
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        applyGains();
        flywheel.setVelocity(targetRpm / 60 * TICKS_PER_REV);
    }

    private void stopFlywheel() {
        running = false;
        measuring = false;
        flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        flywheel.setPower(0);
    }

    private void adjustGains() {
        double oldP = p;
        double oldF = f;
        double step = STEPS[stepIndex];

        if (gamepad1.dpad_up && !lastUp) {
            p += step;
        }
        if (gamepad1.dpad_down && !lastDown) {
            p = Math.max(0, p - step);
        }
        if (gamepad1.dpad_right && !lastRight) {
            f += step;
        }
        if (gamepad1.dpad_left && !lastLeft) {
            f = Math.max(0, f - step);
        }
        if (gamepad1.right_bumper && !lastBumper) {
            stepIndex = (stepIndex + 1) % STEPS.length;
        }

        lastUp = gamepad1.dpad_up;
        lastDown = gamepad1.dpad_down;
        lastLeft = gamepad1.dpad_left;
        lastRight = gamepad1.dpad_right;
        lastBumper = gamepad1.right_bumper;

        if (p != oldP || f != oldF) {
            applyGains();
            resetTracking();
        }
    }

    private void applyGains() {
        flywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(p, 0, 0, f));
    }

    private void resetTracking() {
        reachedSpeed = false;
        lowestRpm = 0;
        highestRpm = 0;
    }

    private void trackSpeed(double rpm) {
        if (!running) {
            return;
        }
        if (!reachedSpeed) {
            if (Math.abs(targetRpm - rpm) < targetRpm * 0.05) {
                reachedSpeed = true;
                lowestRpm = rpm;
                highestRpm = rpm;
            }
            return;
        }
        lowestRpm = Math.min(lowestRpm, rpm);
        highestRpm = Math.max(highestRpm, rpm);
    }
}