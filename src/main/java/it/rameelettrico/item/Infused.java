package it.rameelettrico.item;

/** Tutte le armi infuse: tipo, materiale e carica massima. */
public interface Infused {
	enum Kind { SWORD, AXE, PICKAXE, SPEAR, MACE }

	Kind kind();

	/** true per le armi d'oro: +30% di danno ma 1,7 cariche a colpo. */
	boolean gold();

	default int maxCharge() {
		return kind() == Kind.MACE ? 250 : 780;
	}

	/** Cariche tolte da un colpo "da 1". */
	default float drainPerHit() {
		return gold() ? 1.7F : 1.0F;
	}
}
