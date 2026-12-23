package org.firstinspires.ftc.teamcode.testingNewCode;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

@Configurable
@TeleOp(name = "Launcher Tuner", group = "Tuning")
public class LauncherTuner extends LinearOpMode {
    public static boolean RUN_FLYWHEEL = false;
    public static double TARGET_VELOCITY = 467;
    public static double P = 0;
    public static double F = 0;
    public static double FEED_POWER = 0.75;
    public static double FILTER = 0.3;
    public static double READY_PERCENT = 0.95;

    @Override
    public void runOpMode() throws InterruptedException {
        DcMotorEx flywheel = hardwareMap.get(DcMotorEx.class, "Flywheel");
        CRServo leftOuttake = hardwareMap.get(CRServo.class, "LOutServo");
        CRServo rightOuttake = hardwareMap.get(CRServo.class, "ROutServo");
        VoltageSensor battery = hardwareMap.voltageSensor.iterator().next();
        TelemetryManager panels = PanelsTelemetry.INSTANCE.getTelemetry();

        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        flywheel.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        RUN_FLYWHEEL = false;
        boolean spinning = false;
        boolean lastA = false;
        double appliedP = -1;
        double appliedF = -1;
        double filtered = 0;
        double maxVelocity = 0;

        waitForStart();

        while (opModeIsActive()) {
            if (gamepad1.a && !lastA) spinning = !spinning;
            lastA = gamepad1.a;

            if (gamepad1.b) {
                spinning = false;
                RUN_FLYWHEEL = false;
            }

            boolean fullPower = gamepad1.y && !gamepad1.b;
            boolean running = !fullPower && (spinning || RUN_FLYWHEEL);
            double target = running ? TARGET_VELOCITY : 0;

            double raw = flywheel.getVelocity();
            filtered += FILTER * (raw - filtered);

            if (running) {
                if (P != appliedP || F != appliedF) {
                    appliedP = P;
                    appliedF = F;
                    flywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(P, 0, 0, F));
                }
                setMode(flywheel, DcMotor.RunMode.RUN_USING_ENCODER);
                flywheel.setVelocity(target);
            } else {
                setMode(flywheel, DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                flywheel.setPower(fullPower ? 1 : 0);
            }

            if (fullPower) {
                maxVelocity = Math.max(maxVelocity, filtered);
            }

            double feedPower = gamepad1.right_bumper ? FEED_POWER : 0;
            leftOuttake.setPower(feedPower);
            rightOuttake.setPower(feedPower);

            boolean ready = running && filtered >= target * READY_PERCENT;

            panels.addData("target", target);
            panels.addData("raw", raw);
            panels.addData("filtered", filtered);
            panels.addData("current", flywheel.getCurrent(CurrentUnit.AMPS));
            panels.addData("battery", battery.getVoltage());
            panels.addData("ready", ready ? 1 : 0);
            panels.addData("maxVelocity", maxVelocity);
            panels.addData("suggestedF", maxVelocity > 0 ? 32767 / maxVelocity : 0.0);
            panels.update(telemetry);
        }

        flywheel.setPower(0);
        leftOuttake.setPower(0);
        rightOuttake.setPower(0);
    }

    private void setMode(DcMotorEx motor, DcMotor.RunMode mode) {
        if (motor.getMode() != mode) {
            motor.setMode(mode);
        }
    }
}
