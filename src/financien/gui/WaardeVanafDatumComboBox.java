package financien.gui;

import java.sql.Connection;

/**
 * ComboBox for selection of "vanaf" date from table waarde
 */
public class WaardeVanafDatumComboBox extends WaardeDatumComboBox {

	public WaardeVanafDatumComboBox( final Connection connection,
									 final String selectedWaardeDatumString,
									 final String selectedRendementVanafDatumString ) {
		super( connection, selectedWaardeDatumString, selectedRendementVanafDatumString );
	}

	public void setupWaardeVanafDatumComboBox( final String selectedWaardeDatumString,
											   final String selectedRendementVanafDatumString ) {
		setupWaardeDatumComboBox( selectedWaardeDatumString, selectedRendementVanafDatumString, true );
	}
}
