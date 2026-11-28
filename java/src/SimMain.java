/**
 * Entry point of the simulator jar. A jar's manifest can name the main class but cannot
 * pass arguments, so this class starts Main as if it had been run with --sim.
 * Extra arguments (for example --nogui) are passed on after --sim.
 */
public class SimMain {

    public static void main(String[] args) {
        String[] withSim = new String[args.length + 1];
        withSim[0] = "--sim";
        for (int i = 0; i < args.length; i++) {
            withSim[i + 1] = args[i];
        }
        Main.main(withSim);
    }
}
