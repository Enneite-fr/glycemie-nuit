package fr.glycemie.nuit;

/** Application d'où vient la glycémie affichée. */
public enum Source {
    CAMAPS(R.string.source_camaps, true, R.string.help_camaps),
    DEXCOM(R.string.source_dexcom, true, R.string.help_dexcom),
    JUGGLUCO(R.string.source_juggluco, false, R.string.help_juggluco),
    LIBRE(R.string.source_libre, false, R.string.help_libre),
    XDRIP(R.string.source_xdrip, false, R.string.help_xdrip),
    OTHER(R.string.source_other, true, R.string.help_other);

    public final int label;
    public final boolean usesNotifications;
    public final int help;

    Source(int label, boolean usesNotifications, int help) {
        this.label = label;
        this.usesNotifications = usesNotifications;
        this.help = help;
    }

    /** Vrai si les notifications de cette application sont à lire pour cette source. */
    boolean reads(String packageName, String otherPackage) {
        switch (this) {
            case CAMAPS:
                return packageName.startsWith("com.camdiab.");
            case DEXCOM:
                // Dexcom Follow affiche la glycémie d'une autre personne.
                return packageName.startsWith("com.dexcom.") && !packageName.startsWith("com.dexcom.follow");
            case OTHER:
                return packageName.equals(otherPackage);
            default:
                return false;
        }
    }

    /** CamAPS et Dexcom G6 ont une notification permanente : leurs autres notifications sont des alertes. */
    boolean onlyOngoing(String packageName) {
        return this == CAMAPS || packageName.startsWith("com.dexcom.g6");
    }
}
