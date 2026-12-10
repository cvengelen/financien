package financien.gui;

import javax.swing.*;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * ComboBox for selection of date from table waarde
 */
public class WaardeDatumComboBox extends JComboBox< String > {
	private final Logger logger = Logger.getLogger( "financien.gui.WaardeDatumComboBox" );

	private Connection connection;

	public WaardeDatumComboBox( final Connection connection,
								final String     selectedWaardeDatumString ) {
		this.connection = connection;

		setupWaardeDatumComboBox( selectedWaardeDatumString, false );
	}

	public WaardeDatumComboBox( final Connection connection,
								final String     selectedWaardeDatumString,
								final boolean    vanaf ) {
		this.connection = connection;

		if ( vanaf || selectedWaardeDatumString == null || selectedWaardeDatumString.length( ) == 0 ) return;

		setupWaardeDatumComboBox( selectedWaardeDatumString, false );
	}

	public void setupWaardeDatumComboBox( final String selectedWaardeDatumString ) {
		setupWaardeDatumComboBox( selectedWaardeDatumString, false );
	}

	public void setupWaardeDatumComboBox( final String selectedWaardeDatumString, boolean vanaf ) {
		// Remove all existing combo box items
		removeAllItems( );

		// Add first empty item to force selection of non-empty item
		if ( !vanaf )  addItem( "" );

		try {
			// Fill the combo box and hash table
			String waardeDatumQueryString = "SELECT DISTINCT datum FROM waarde ";
			if ( vanaf && selectedWaardeDatumString != null && !selectedWaardeDatumString.isEmpty( ) ) {
				waardeDatumQueryString += " WHERE datum < '" + selectedWaardeDatumString + "'";
			}
			waardeDatumQueryString += " ORDER BY datum DESC";

			final Statement statement = connection.createStatement( );
			final ResultSet resultSet = statement.executeQuery( waardeDatumQueryString );

			boolean isFirst = true;
			while ( resultSet.next( ) ) {
				String waardeDatumString = resultSet.getString( 1 );

				// Add the waardeDatumString to the combo box
				addItem( waardeDatumString );

				// Check if this is the selected datum
				if ( vanaf ) {
					// Select the very first item in the vanaf datum combobox
					if ( isFirst ) setSelectedItem( waardeDatumString );
				} else {
					if ( ( selectedWaardeDatumString != null ) &&
							( waardeDatumString.equals( selectedWaardeDatumString ) ) ) {
						// Select this datum
						setSelectedItem(waardeDatumString);
					}
				}
				isFirst = false;
			}
		} catch ( SQLException sqlException ) {
			logger.severe( "SQLException: " + sqlException.getMessage( ) );
		}

		setMaximumRowCount( 20 );
	}

	public String getSelectedWaardeDatumString( ) {
		return ( String )getSelectedItem( );
	}
}

