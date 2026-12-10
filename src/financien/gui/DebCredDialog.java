package financien.gui;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.sql.Statement;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EtchedBorder;
import java.util.logging.*;
import java.util.regex.*;

/**
 * Dialog to insert or update a record in deb_cred
 */
public class DebCredDialog {
	final private Logger logger = Logger.getLogger( "financien.gui.DebCredDialog" );

	private final Connection connection;
	private final JFrame parentFrame;
	private JDialog dialog;

	private int debCredId = 0;
	private String debCredRekeningString;
	private String debCredNaamString;
	private String debCredZoektermString;
	private String debCredOmschrijvingString;
	private int debCredRubriekId;

	private final String mutatieTegenRekeningString;
	private final String mutatieNaamOmschrijvingString;

	private final String mutatieMededelingenString;

	final Font dialogFont = new Font( "Dialog", Font.BOLD, 12 );

	private DebCredComboBox debCredComboBox;
	private JTextField debCredNaamTextField;
	private JTextField debCredZoektermTextField;
	private JTextField debCredOmschrijvingTextField;
	private RubriekComboBox rubriekComboBox;

	private JButton insertDebCredButton;
	private JButton updateDebCredButton;

	// Pattern to find a single quote in the titel, to be replaced
	// with escaped quote (the double slashes are really necessary)
	final Pattern quotePattern = Pattern.compile( "\\'" );


	public DebCredDialog( final Connection connection,
						  final JFrame	   parentFrame,
						  final int        selectedDebCredId,
						  final String     mutatieTegenRekeningString,
						  final String	   mutatieNaamOmschrijvingString,
						  final String     mutatieMededelingenString ) {
		this.connection = connection;
		this.parentFrame = parentFrame;
		this.debCredId = selectedDebCredId;
		this.mutatieTegenRekeningString = mutatieTegenRekeningString;
		this.mutatieNaamOmschrijvingString = mutatieNaamOmschrijvingString;
		this.mutatieMededelingenString = mutatieMededelingenString;

		initialise( );
	}

	private void initialise( ) {
		dialog = new JDialog( parentFrame, "Deb/Cred", true );
		final Container container = dialog.getContentPane( );

		// Set grid bag layout manager
		container.setLayout( new GridBagLayout( ) );
		GridBagConstraints constraints = new GridBagConstraints( );

		constraints.insets = new Insets( 20, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 0;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "Mutatie tegenrekening:" ), constraints );

		constraints.insets = new Insets( 20, 10, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.anchor = GridBagConstraints.WEST;
		container.add( new JLabel( mutatieTegenRekeningString ), constraints );

		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 1;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "Mutatie naam/omschrijving:" ), constraints );

		constraints.insets = new Insets( 5, 10, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.anchor = GridBagConstraints.WEST;
		container.add( new JLabel( mutatieNaamOmschrijvingString ), constraints );

		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 2;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "Mutatie mededelingen:" ), constraints );

		// De mutatie mededelingen is een TextField zodat copy/paste mogelijk is
		final JTextField mutatieMededelingenTextField = new JTextField( mutatieMededelingenString, 80 );
		mutatieMededelingenTextField.setFont( dialogFont );
		mutatieMededelingenTextField.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
		// Het mutatie mededelingen veld kan niet gewijzigd worden
		mutatieMededelingenTextField.setEditable( false );

		constraints.insets = new Insets( 5, 10, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.anchor = GridBagConstraints.WEST;
		constraints.gridwidth = 2;
		constraints.weightx = 1d;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		container.add( mutatieMededelingenTextField, constraints );
		constraints.gridwidth = 1;
		constraints.weightx = 0d;
		constraints.fill = GridBagConstraints.NONE;

		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 8;
		constraints.gridheight = 2;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "DebCred:" ), constraints );

		// Set up a JComboBox with the results of the query on debCred
		debCredComboBox = new DebCredComboBox( connection, debCredId, mutatieTegenRekeningString, true );
		debCredComboBox.addActionListener( ( ActionEvent actionEvent ) -> {
			// Get the selected DebCred ID
			debCredId = debCredComboBox.getSelectedDebCredId( );

			// Set the dialog fields to the values related to this Deb/Cred
			setDebCredFields( debCredId );
		} );

		constraints.insets = new Insets( 5, 5, 5, 5 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.anchor = GridBagConstraints.WEST;
		container.add( debCredComboBox, constraints );

		final ActionListener selectDebCredActionListener = ( ActionEvent actionEvent ) -> {
			if ( actionEvent.getActionCommand( ).equals( "selectRekening" ) ) {
				debCredComboBox.setupDebCredComboBox( debCredId, mutatieTegenRekeningString, "", true );
			}

			if ( actionEvent.getActionCommand( ).equals( "selectDebCred" ) ) {
				String selectDebCredString = ( String )JOptionPane.showInputDialog( dialog,
						"Deb/Cred:",
						"Deb/Cred filter dialog",
						JOptionPane.QUESTION_MESSAGE,
						null,
						null,
						mutatieNaamOmschrijvingString );
				debCredComboBox.setupDebCredComboBox( debCredId, "", selectDebCredString, true );
			}
		};

		JButton selectRekeningButton = new JButton( "Select rekening" );
		selectRekeningButton.setActionCommand( "selectRekening" );
		selectRekeningButton.addActionListener( selectDebCredActionListener );

		constraints.insets = new Insets( 5, 5, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.gridheight = 1;
		container.add( selectRekeningButton, constraints );

		JButton selectDebCredTracksButton = new JButton( "Select Deb/Cred" );
		selectDebCredTracksButton.setActionCommand( "selectDebCred" );
		selectDebCredTracksButton.addActionListener( selectDebCredActionListener );

		constraints.gridy = 9;
		container.add( selectDebCredTracksButton, constraints );

		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 10;
		constraints.gridwidth = 1;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "Deb/Cred naam:" ), constraints );

		debCredNaamTextField = new JTextField( "", 30 );
		debCredNaamTextField.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
		debCredNaamTextField.setFont( dialogFont );

		constraints.insets = new Insets( 5, 10, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.gridwidth = 2;
		constraints.weightx = 1d;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		constraints.anchor = GridBagConstraints.WEST;
		container.add( debCredNaamTextField, constraints );
		constraints.weightx = 0d;
		constraints.fill = GridBagConstraints.NONE;

		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 11;
		constraints.gridwidth = 1;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "Deb/Cred zoekterm:" ), constraints );

		debCredZoektermTextField = new JTextField( "", 30 );
		debCredZoektermTextField.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
		debCredZoektermTextField.setFont( dialogFont );

		constraints.insets = new Insets( 5, 10, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.gridwidth = 2;
		constraints.weightx = 1d;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		constraints.anchor = GridBagConstraints.WEST;
		container.add( debCredZoektermTextField, constraints );
		constraints.weightx = 0d;
		constraints.fill = GridBagConstraints.NONE;

		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 12;
		constraints.gridwidth = 1;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "Deb/Cred omschrijving:" ), constraints );

		debCredOmschrijvingTextField = new JTextField( "", 30 );
		debCredOmschrijvingTextField.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
		debCredOmschrijvingTextField.setFont( dialogFont );

		constraints.insets = new Insets( 5, 10, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.gridwidth = 2;
		constraints.weightx = 1d;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		constraints.anchor = GridBagConstraints.WEST;
		container.add( debCredOmschrijvingTextField, constraints );
		constraints.weightx = 0d;
		constraints.fill = GridBagConstraints.NONE;

		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 13;
		constraints.gridwidth = 1;
		constraints.anchor = GridBagConstraints.EAST;
		container.add( new JLabel( "Default rubriek:" ), constraints );

		rubriekComboBox = new RubriekComboBox( connection, 0, true );

		constraints.insets = new Insets( 5, 10, 5, 20 );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.gridwidth = 2;
		constraints.anchor = GridBagConstraints.WEST;
		container.add( rubriekComboBox, constraints );

		JPanel editButtonPanel = new JPanel( );

		class EditDebCredActionListener implements ActionListener {
			public void actionPerformed( ActionEvent actionEvent ) {
				boolean result = true;

				if ( actionEvent.getActionCommand( ).equals( "insert" ) ) {
					result = insertDebCred( );
				} else if ( actionEvent.getActionCommand( ).equals( "update" ) ) {
					result = updateDebCred( );
				}

				// Any other actionCommand, including cancel, has no action
				if ( result ) {
					dialog.setVisible( false );
					// Release all dialog resources
					dialog.dispose();
				}
			}
		}
		final EditDebCredActionListener editDebCredActionListener = new EditDebCredActionListener( );

		insertDebCredButton = new JButton( "Insert" );
		insertDebCredButton.setActionCommand( "insert" );
		insertDebCredButton.addActionListener( editDebCredActionListener );
		editButtonPanel.add( insertDebCredButton );

		updateDebCredButton = new JButton( "Update" );
		updateDebCredButton.setActionCommand( "update" );
		updateDebCredButton.setEnabled( false );
		updateDebCredButton.addActionListener( editDebCredActionListener );
		editButtonPanel.add( updateDebCredButton );

		JButton closeButton = new JButton( "Close" );
		closeButton.addActionListener( editDebCredActionListener );
		editButtonPanel.add( closeButton );

		constraints.insets = new Insets( 5, 20, 20, 20 );
		constraints.gridx = 0;
		constraints.gridy = 14;
		constraints.gridwidth = 6;
		constraints.anchor = GridBagConstraints.CENTER;
		container.add( editButtonPanel, constraints );

		// Set the dialog fields to the values related to this Deb/Cred
		setDebCredFields( debCredId );

		dialog.setSize( 900, 400 );
		dialog.setDefaultCloseOperation( JFrame.DISPOSE_ON_CLOSE );
		dialog.setVisible( true );
	}

	private void setDebCredFields( int debCredId ) {
		// Check if debCred has been selected
		if ( debCredId == 0 ) {
			debCredRubriekId = 0;
			rubriekComboBox.setSelectedRubriekId( debCredRubriekId );

			debCredNaamString = "";
			debCredNaamTextField.setText( debCredNaamString );
			debCredZoektermString = "";
			debCredZoektermTextField.setText( debCredZoektermString );
			debCredOmschrijvingString = "";
			debCredOmschrijvingTextField.setText( debCredOmschrijvingString );

			updateDebCredButton.setEnabled( false );

			return;
		}

		try {
			Statement statement = connection.createStatement( );
			ResultSet resultSet = statement.executeQuery( "SELECT rekening, rubriek_id, deb_cred, zoekterm, omschrijving" +
					" FROM deb_cred WHERE deb_cred_id = " + debCredId );
			if ( ! resultSet.next( ) ) {
				logger.severe( "Could not get record for deb_cred_id " + debCredId + " in deb_cred" );
				return;
			}

			debCredRekeningString = resultSet.getString( 1 );

			debCredRubriekId = resultSet.getInt( 2 );
			rubriekComboBox.setSelectedRubriekId( debCredRubriekId );

			debCredNaamString = resultSet.getString( 3 );
			debCredNaamTextField.setText( debCredNaamString );

			debCredZoektermString = resultSet.getString( 4 );
			debCredZoektermTextField.setText( debCredZoektermString );

			debCredOmschrijvingString = resultSet.getString( 5 );
			debCredOmschrijvingTextField.setText( debCredOmschrijvingString );

			updateDebCredButton.setEnabled( true );
		} catch ( SQLException sqlException ) {
			JOptionPane.showMessageDialog(parentFrame,
					"SQLException: " + sqlException.getMessage(),
					"DebCredDialog error",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "SQLException: " + sqlException.getMessage( ) );
			updateDebCredButton.setEnabled( false );
		}
	}

	private boolean insertDebCred( ) {
		String insertString = "INSERT INTO deb_cred SET";

		if ( mutatieTegenRekeningString == null || mutatieTegenRekeningString.isEmpty( ) ) {
			insertString += " rekening = ''";
		} else {
			insertString += " rekening = '" + mutatieTegenRekeningString + "'";
		}

		String insertDebCredNaamString = debCredNaamTextField.getText( );
		if ( insertDebCredNaamString == null || insertDebCredNaamString.isEmpty( ) ) {
			JOptionPane.showMessageDialog(parentFrame,
					"Insert van deb_cred met lege Deb/Cred naam is niet toegestaan",
					"DebCredDialog error",
					JOptionPane.ERROR_MESSAGE);
			return false;
		}

		// Matcher to find single quotes in deb_cred, in order to replace these
		// with escaped quotes (the quadruple slashes are really necessary)
		final Matcher insertDebCredNaamQuoteMatcher = quotePattern.matcher(insertDebCredNaamString);
		insertString += ", deb_cred = '" + insertDebCredNaamQuoteMatcher.replaceAll( "\\\\'" ) + "'";

		String insertDebCredZoektermString = debCredZoektermTextField.getText( );
		if ( insertDebCredZoektermString == null || insertDebCredZoektermString.isEmpty( ) ) {
			// Speciaal geval voor zoekterm: een lege zoekterm moet als null in de tabel gezet worden
			insertString += ", zoekterm = null";
		} else {
			insertString += ", zoekterm = '" + insertDebCredZoektermString + "'";
		}

		String insertDebCredOmschrijvingString = debCredOmschrijvingTextField.getText( );
		if ( insertDebCredOmschrijvingString == null || insertDebCredOmschrijvingString.isEmpty( ) ) {
			insertString += ", omschrijving = ''";
		} else {
			// Matcher to find single quotes in omschrijvingString, in order to replace these
			// with escaped quotes (the quadruple slashes are really necessary)
			final Matcher updateDebCredOmschrijvingQuoteMatcher = quotePattern.matcher(insertDebCredOmschrijvingString);
			insertString += ", omschrijving = '" + updateDebCredOmschrijvingQuoteMatcher.replaceAll( "\\\\'" ) + "'";
		}

		int insertRubriekId = rubriekComboBox.getSelectedRubriekId( );
		if ( insertRubriekId != 0 ) insertString += ", rubriek_id = " + insertRubriekId;

		try {
			Statement statement = connection.createStatement( );
			ResultSet resultSet = statement.executeQuery( "SELECT MAX( deb_cred_id ) FROM deb_cred" );
			if ( ! resultSet.next( ) ) {
				logger.severe( "Could not get maximum for deb_cred_id in deb_cred" );
				return false;
			}
			debCredId = resultSet.getInt( 1 ) + 1;
			insertString += ", deb_cred_id = " + debCredId;

			logger.fine( "insertString: " + insertString );
			if ( statement.executeUpdate( insertString ) != 1 ) {
				logger.severe( "Could not insert in deb_cred" );
				return false;
			}
		} catch ( SQLException sqlException ) {
			JOptionPane.showMessageDialog(parentFrame,
					"SQLException: " + sqlException.getMessage(),
					"DebCredDialog error",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "SQLException: " + sqlException.getMessage( ) );
			return false;
		}

		return true;
	}

	private String updateString = null;

	private void addToUpdateString( String additionalUpdateString ) {
		if ( updateString == null ) {
			updateString = additionalUpdateString;
		} else {
			updateString += ", " + additionalUpdateString;
		}
	}

	private boolean updateDebCred( ) {
		if ( debCredId == 0 ) {
			logger.severe( "No Deb/Cred selected");
			return false;
		}

		String updateDebCredNaamString = debCredNaamTextField.getText( );
		int result = JOptionPane.showConfirmDialog( dialog,
				"Deb/Cred " + debCredNaamString + " met rekening " + debCredRekeningString +
						"\nbijwerken naar " + updateDebCredNaamString +
						" met rekening " + mutatieTegenRekeningString + " ?",
				"Deb/Cred",
				JOptionPane.YES_NO_OPTION,
				JOptionPane.QUESTION_MESSAGE,
				null );

		if ( result != JOptionPane.YES_OPTION ) return false;

		// Initialise string holding the update query
		updateString = null;

		if ( mutatieTegenRekeningString == null ) {
			logger.severe( "Tegenrekening in mutatie data is null" );
			return false;
		}
		addToUpdateString( "rekening = '" + mutatieTegenRekeningString + "'" );

		int rubriekId = rubriekComboBox.getSelectedRubriekId( );
		if ( rubriekId != debCredRubriekId ) {
			addToUpdateString( "rubriek_id = '" + rubriekId + "'" );
		}

		// Do not update when current Deb/Cred is null and update Deb/Cred is also null,
		// or when current Deb/Cred equals update Deb/Cred
		if ( ( ( debCredNaamString != null ) || ( !updateDebCredNaamString.isEmpty( ) ) ) &&
				( !updateDebCredNaamString.equals( debCredNaamString ) ) ) {
			if ( updateDebCredNaamString.isEmpty( ) ) {
				addToUpdateString( "deb_cred = ''" );
			} else {
				// Matcher to find single quotes in deb_cred, in order to replace these
				// with escaped quotes (the quadruple slashes are really necessary)
				final Matcher quoteMatcher = quotePattern.matcher( updateDebCredNaamString );
				addToUpdateString( "deb_cred = '" + quoteMatcher.replaceAll( "\\\\'" ) + "'" );
			}
		}

		// Do not update when current zoekterm is null and update zoekterm is also null,
		// or when current zoekterm equals update zoekterm
		String updateDebCredZoektermString = debCredZoektermTextField.getText( );
		if ( ( ( debCredZoektermString != null ) || ( !updateDebCredZoektermString.isEmpty( ) ) ) &&
				( !updateDebCredZoektermString.equals( debCredZoektermString ) ) ) {
			if ( updateDebCredZoektermString.isEmpty( ) ) {
				// Speciaal geval voor zoekterm: een lege zoekterm moet als null in de tabel gezet worden
				addToUpdateString( "zoekterm = null" );
			} else {
				addToUpdateString( "zoekterm = '" + updateDebCredZoektermString + "'" );
			}
		}

		// Do not update when current omschrijving is null and update omschrijving is also null,
		// or when current omschrijving equals update omschrijving
		String updateDebCredOmschrijvingString = debCredOmschrijvingTextField.getText( );
		if ( ( ( debCredOmschrijvingString != null ) || ( !updateDebCredOmschrijvingString.isEmpty( ) ) ) &&
				( !updateDebCredOmschrijvingString.equals( debCredOmschrijvingString ) ) ) {
			if ( updateDebCredOmschrijvingString.isEmpty( ) ) {
				addToUpdateString( "omschrijving = ''" );
			} else {
				// Matcher to find single quotes in omschrijving, in order to replace these
				// with escaped quotes (the quadruple slashes are really necessary)
				final Matcher quoteMatcher = quotePattern.matcher( updateDebCredOmschrijvingString );
				addToUpdateString( "omschrijving = '" + quoteMatcher.replaceAll( "\\\\'" ) + "'" );
			}
		}

		// Check if any update is necessary at all
		if ( updateString == null ) {
			logger.info( "No update necessary" );
			return true;
		}

		updateString  = "UPDATE deb_cred SET " + updateString;
		updateString += " WHERE deb_cred_id = " + debCredId;
		logger.fine( "updateString: " + updateString );

		try {
			Statement statement = connection.createStatement( );
			int nUpdate = statement.executeUpdate( updateString );
			if ( nUpdate != 1 ) {
				String errorString = ( "Could not update record with deb_cred_id " + debCredId +
						" in deb_cred" );
				JOptionPane.showMessageDialog( dialog,
						errorString,
						"Deb/Cred",
						JOptionPane.ERROR_MESSAGE);
				logger.severe( errorString );
				return false;
			}
		} catch ( SQLException sqlException ) {
			JOptionPane.showMessageDialog(parentFrame,
					"SQLException: " + sqlException.getMessage(),
					"DebCredDialog error",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "SQLException: " + sqlException.getMessage( ) );
			return false;
		}

		// Sla de gewijzigde deb/cred op voor het deb/cred frame
		debCredNaamString = updateDebCredNaamString;

		return true;
	}

	public int getDebCredId( ) {
		return debCredId;
	}

	public int getRubriekId( ) {
		return rubriekComboBox.getSelectedRubriekId( );
	}

	public String getDebCredString( ) {
		return debCredNaamString;
	}

	public String getDebCredRekeningString( ) {
		return debCredRekeningString;
	}
}
