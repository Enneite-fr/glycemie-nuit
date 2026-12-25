package fr.glycemie.nuit;

/** Application d'où vient la glycémie affichée. */
public enum Source {
    CAMAPS("CamAPS FX", true, "Lue dans la notification permanente de CamAPS FX. Si CamAPS ne donne plus rien depuis 15 minutes, xDrip+ prend le relais s'il est configuré."),
    DEXCOM("Dexcom", true, "G6, G7, ONE, ONE+ et Stelo. Lue dans la notification de l'application Dexcom, qui doit rester activée dans Android."),
    JUGGLUCO("Juggluco", false, "Dans Juggluco : Paramètres, Données à échanger, « Glucodata », puis cocher Glycémie Nuit."),
    LIBRE("FreeStyle Libre", false, "L'application d'Abbott ne partage pas sa glycémie avec les autres applications. Il faut passer par l'une de ces deux applications :\n\n• GlucoDataHandler, qui suit LibreLinkUp : activer « Transférer les valeurs de glycémie », diffusion glucodata, et choisir Glycémie Nuit.\n\n• Juggluco, qui lit directement le capteur : Paramètres, Données à échanger, « Glucodata », puis cocher Glycémie Nuit."),
    XDRIP("xDrip+", false, "Dans xDrip+ : Paramètres, Inter-app settings, activer « Broadcast locally » et « Compatible Broadcast ». Dans « Identify receiver », ajouter fr.glycemie.nuit."),
    OTHER("Autre application", true, "Lue dans la notification de l'application choisie, si elle y affiche la glycémie seule (par exemple Eversense, Guardian ou AiDEX). Vérifier que la valeur affichée est la bonne.");

    public final String label;
    public final boolean usesNotifications;
    public final String help;

    Source(String label, boolean usesNotifications, String help) {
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
