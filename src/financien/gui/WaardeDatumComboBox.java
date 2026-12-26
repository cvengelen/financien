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

	private final Connection connection;

	public WaardeDatumComboBox( final Connection connection ) {
		this.connection = connection;

		setupWaardeDatumComboBox( null, null, false );
	}

	public WaardeDatumComboBox( final Connection connection,
								final String     selectedWaardeDatumString,
								final String     selectedRendementVanafDatumString ) {
		this.connection = connection;

		setupWaardeDatumComboBox( selectedWaardeDatumString, selectedRendementVanafDatumString, true );
	}

	public void setupWaardeDatumComboBox( final String selectedWaardeDatumString ) {
		setupWaardeDatumComboBox( selectedWaardeDatumString, null, false );
	}

	public void setupWaardeDatumComboBox( final String selectedWaardeDatumString,
										  final String selectedRendementVanafDatumString,
										  boolean      vanaf ) {
		// Remove all existing combo box items
		removeAllItems( );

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

				// Check if the ComboBox is set up for the rendement vanaf date, or if the selected date is not set
				if ( ( vanaf  && ( selectedRendementVanafDatumString == null || selectedRendementVanafDatumString.isEmpty( ) ) ) ||
				     ( !vanaf && ( selectedWaardeDatumString         == null || selectedWaardeDatumString.isEmpty( ) ) ) ) {
					// Check if this is the first date
					if ( isFirst ) {
						// Select the first item
						setSelectedItem( waardeDatumString );
					}
				} else if ( ( vanaf  && waardeDatumString.equals( selectedRendementVanafDatumString ) ) ||
						    ( !vanaf && waardeDatumString.equals( selectedWaardeDatumString ) ) ) {
					// Select this waarde datum
					setSelectedItem( waardeDatumString );
				}
				if ( isFirst ) isFirst = false;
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

