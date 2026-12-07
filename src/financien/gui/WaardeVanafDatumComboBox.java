package financien.gui;

import java.sql.Connection;
import java.util.logging.Logger;

/**
 * ComboBox for selection of "vanaf" date from table waarde
 */
public class WaardeVanafDatumComboBox extends WaardeDatumComboBox {
	private final Logger logger = Logger.getLogger("financien.gui.WaardeVanafDatumComboBox");

	private Connection connection;

	public WaardeVanafDatumComboBox(final Connection connection,
									final String selectedWaardeDatumString) {
		super(connection, selectedWaardeDatumString, true);
	}

	public void setupWaardeVanafDatumComboBox( final String selectedWaardeDatumString ) {
		setupWaardeDatumComboBox( selectedWaardeDatumString, true );
	}
}
