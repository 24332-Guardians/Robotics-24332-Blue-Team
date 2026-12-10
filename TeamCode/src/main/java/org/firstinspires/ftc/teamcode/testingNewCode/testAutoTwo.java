package org.firstinspires.ftc.teamcode.testingNewCode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

@Autonomous
public class testAutoTwo extends LinearOpMode {

    public static final double FLYWHEEL_TARGET_RPM = 4000.0;
    public static final double TICKS_PER_REV = 28.0;
    public static final double TARGET_TICKS_PER_SEC = (FLYWHEEL_TARGET_RPM/60) * TICKS_PER_REV;
    private ElapsedTime runtime = new ElapsedTime();


    @Override
    public void runOpMode() throws InterruptedException {

        mechanics mechanics = new mechanics();

        if (opModeIsActive()){
            runtime.reset();

            while (runtime.seconds() < 4) {
                mechanics.flywheelToLaunch(TARGET_TICKS_PER_SEC, .2);
            }
            mechanics.flywheelSpeed(0, true);
            mechanics.outtakePower(0, true);

            runtime.reset();

            while (runtime.seconds() < .75) {
                mechanics.driveJoysticksBot(0, 1, 0);
            }

            runtime.reset();

            while (runtime.seconds() < .5) {
                mechanics.driveJoysticksBot(1, 0, 0);
            }

            runtime.reset();

            while (runtime.seconds() < 2) {
                mechanics.driveJoysticksBot(0, 1, 0);
            }
            mechanics.driveJoysticksBot(0, 0, 0);
        }
    }
}
