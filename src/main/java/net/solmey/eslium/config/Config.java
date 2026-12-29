package net.solmey.eslium.config;

import net.solmey.eslium.config.predictions.Crystal;
import net.solmey.eslium.config.predictions.Minecart;
import net.solmey.eslium.config.predictions.Pick;

public class Config {

    public boolean enabled = true;
    public int version = 1;
    //public boolean advancedMode; // anticheat bypass toggle
    public Crystal crystal = new Crystal();
    public Minecart minecart = new Minecart();
    public Pick pick = new Pick();
    public int simulatedDesync = 0; // Percentage
    public int tickTimeTolerance = 100; // Percentage
}
