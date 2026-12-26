// frame to inspect waarde for all rekeningen for a specific date

package financien.waardedatum;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.sql.Statement;

import java.util.*;
import java.util.logging.*;
import java.text.*;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.border.*;

import financien.gui.WaardeDatumComboBox;
import financien.gui.WaardeVanafDatumComboBox;
import table.*;

/**
 * Frame to show, insert and update waarde for all rekeningen for a specific date.
 * @author Chris van Engelen
 */
public class ShowWaardeDatum extends JInternalFrame {
   final private Logger logger = Logger.getLogger( ShowWaardeDatum.class.getCanonicalName() );

	private final Connection connection;
	private final JFrame parentFrame;

	private WaardeDatumTableModel waardeDatumTableModel;
	private TableSorter waardeDatumTableSorter;
	private JTable waardeDatumTable;

	private WaardeDatumComboBox waardeDatumComboBox;
	private String selectedWaardeDatumString = null;
	private String selectedRendementVanafDatumString = null;

	private static final SimpleDateFormat dateFormat = new SimpleDateFormat( "yyyy-MM-dd" );
	private static final String euroDatumString = "2002-01-01";
	private static final String euroKoersenDatumString = "1999-01-01";
	private Date euroDatumDate;
	private Date euroKoersenDatumDate;

	private static final int maximumRekeningTypeId = 10;    // Maximum value field rekening_type_id in table rekening_type
	public static final Integer[] GELD_REKENING_TYPE_IDS = new Integer[] { 1, 2, 3, 6, 8, 9 };
	public static final Set<Integer> geldRekeningTypeIds = new HashSet<>(Arrays.asList(GELD_REKENING_TYPE_IDS));
	public static final Integer[] AANDELEN_REKENING_TYPE_IDS = new Integer[] { 4, 5, 7, 10 };
	public static final Set<Integer> aandelenRekeningTypeIds = new HashSet<>(Arrays.asList(AANDELEN_REKENING_TYPE_IDS));

	private final String[] rekeningTypeString = new String[ maximumRekeningTypeId + 1 ];
	private final String[] rekeningTypeTotaalFieldString = new String[ maximumRekeningTypeId + 1 ];
	private JTextField totaalTextField = new JTextField( );
	private String selectQueryTotaalString;

	private final HashMap<Integer, JLabel> rekeningTypeLabelHashMap = new HashMap<>();
	private final HashMap<Integer, JTextField> rekeningTypeTotaalTextFieldHashMap = new HashMap<>();

	private JTextField totaalKoersenDatumTextField = new JTextField( );
	private String totaalKoersenDatumString = null;
	private Date totaalKoersenDatumDate;

	private final DecimalFormat[] saldoDecimalFormat = new DecimalFormat[ maximumRekeningTypeId + 1 ];

	private static final DecimalFormat euroDecimalFormat = new DecimalFormat( "€ #0.00;EUR -#" );
	private static final DecimalFormat nlgDecimalFormat = new DecimalFormat( "NLG #0.00;NLG -#" );
	private static final DecimalFormat usdDecimalFormat = new DecimalFormat( "$ #0.00;USD -#" );
	private static final DecimalFormat percentDecimalFormat = new DecimalFormat( "% #0.0;% -#" );

	private static final String closeActionCommandString = "close";
	private static final String insertActionCommandString = "insert";
	private static final String updateActionCommandString = "update";
	private static final String exportActionCommandString = "export";

	public ShowWaardeDatum( final Connection connection, final JFrame parentFrame, int x, int y ) {
		super("Show waarde op datum", true, true, true, true);

		this.connection = connection;
		this.parentFrame = parentFrame;

		// Do not allow incorrect dates (e.g., day>31)
		dateFormat.setLenient( false );

		// Get date from datum string objects
		try {
			euroDatumDate = dateFormat.parse( euroDatumString );
			euroKoersenDatumDate = dateFormat.parse( euroKoersenDatumString );
		} catch ( ParseException parseException ) {
			logger.severe( "Euro datum parse exception: " + parseException.getMessage( ) );
			return;
		}

		final Container container = getContentPane( );

		// Set grid bag layout manager
		container.setLayout( new GridBagLayout( ) );
		GridBagConstraints constraints = new GridBagConstraints( );

		constraints.anchor = GridBagConstraints.EAST;
		constraints.insets = new Insets( 20, 50, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 0;
		container.add( new JLabel( "Datum:" ), constraints );

		// Set up a JComboBox with the results of the query on datum in table waarde
		waardeDatumComboBox = new WaardeDatumComboBox( connection );

		constraints.anchor = GridBagConstraints.WEST;
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.insets = new Insets( 20, 5, 5, 20 );
		container.add( waardeDatumComboBox, constraints );

		constraints.anchor = GridBagConstraints.EAST;
		constraints.insets = new Insets( 5, 20, 5, 5 );
		constraints.gridx = 0;
		constraints.gridy = 1;
		container.add( new JLabel( "Rendement vanaf datum:" ), constraints );

		// Get the selected waarde datum
		selectedWaardeDatumString = waardeDatumComboBox.getSelectedWaardeDatumString( );
		try {
			Statement getRendementVanafDatumStatement = connection.createStatement( );
			ResultSet getRendementVanafDatumResultSet =
					getRendementVanafDatumStatement.executeQuery( "SELECT rendement_vanaf_datum " +
							"FROM totaal WHERE datum = '" + selectedWaardeDatumString + "'" );
			if ( getRendementVanafDatumResultSet.next( ) ) {
				selectedRendementVanafDatumString = getRendementVanafDatumResultSet.getString( 1 );
			}
		} catch ( SQLException sqlException ) {
			logger.severe( "SQLException in totaalStatement: " + sqlException.getMessage( ) );
		}
		WaardeVanafDatumComboBox waardeDatumRendementVanafComboBox = new WaardeVanafDatumComboBox( connection,
				selectedWaardeDatumString, selectedRendementVanafDatumString );

		constraints.anchor = GridBagConstraints.WEST;
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.insets = new Insets( 5, 5, 5, 20 );
		container.add( waardeDatumRendementVanafComboBox, constraints );

		waardeDatumComboBox.addActionListener( ( ActionEvent _) -> {
			// Get the selected waarde datum
			selectedWaardeDatumString = waardeDatumComboBox.getSelectedWaardeDatumString( );

			// Check if waarde datum has been selected
			if ( ( selectedWaardeDatumString == null ) || ( selectedWaardeDatumString.isEmpty( ) ) ) {
				// Remove all items from the vanaf datum combobox
				waardeDatumRendementVanafComboBox.removeAllItems( );

				return;
			}

			// Set up the totaal fields and waarde table for the specified date
			setupWaardeDatumTable( selectedWaardeDatumString, container );

			// Set up the vanaf datum combo box starting with dates less than the selected waarde datum date
			selectedRendementVanafDatumString = null;
			try {
				Statement getRendementVanafDatumStatement = connection.createStatement( );
				ResultSet getRendementVanafDatumResultSet =
						getRendementVanafDatumStatement.executeQuery( "SELECT rendement_vanaf_datum " +
								"FROM totaal WHERE datum = '" + selectedWaardeDatumString + "'" );
				if ( getRendementVanafDatumResultSet.next( ) ) {
					selectedRendementVanafDatumString = getRendementVanafDatumResultSet.getString( 1 );
				}
			} catch ( SQLException sqlException ) {
				logger.severe( "SQLException in totaalStatement: " + sqlException.getMessage( ) );
			}
			waardeDatumRendementVanafComboBox.setupWaardeVanafDatumComboBox( selectedWaardeDatumString,
					selectedRendementVanafDatumString );
		} );

		waardeDatumRendementVanafComboBox.addActionListener( ( ActionEvent _) -> {
			// Get the selected waarde datum
			selectedRendementVanafDatumString = waardeDatumRendementVanafComboBox.getSelectedWaardeDatumString( );
		} );

		// Get the values for rekening_type, rekening_pattern, and rekening_totaal_field for all
		// records in table rekening_type and store in the arrays indexed by rekening_type_id.
		try {
			Statement rekeningTypeStatement = connection.createStatement( );
			ResultSet rekeningTypeResultSet =
					rekeningTypeStatement.executeQuery( "SELECT rekening_type_id, rekening_type, " +
							"rekening_pattern, rekening_totaal_field " +
							" FROM rekening_type" );
			while ( rekeningTypeResultSet.next( ) ) {
				final int rekeningTypeId = rekeningTypeResultSet.getInt( 1 );
				rekeningTypeString[ rekeningTypeId ] = rekeningTypeResultSet.getString( 2 );
				saldoDecimalFormat[ rekeningTypeId ] = new DecimalFormat( rekeningTypeResultSet.getString( 3 ) );
				rekeningTypeTotaalFieldString[ rekeningTypeId ] = rekeningTypeResultSet.getString( 4 );
			}
		} catch ( SQLException sqlException ) {
			JOptionPane.showMessageDialog( parentFrame,
					sqlException.getMessage( ),
					"Show waarde datum SQL exception in rekening type",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "SQLException in rekeningTypeStatement: " + sqlException.getMessage( ) );
		}

		// Set up the string used in the SELECT query on the totaal table
		selectQueryTotaalString = "";
		int rekeningTypeId;
		for ( rekeningTypeId = 1; rekeningTypeId <= maximumRekeningTypeId; rekeningTypeId++ ) {
			selectQueryTotaalString += rekeningTypeTotaalFieldString[ rekeningTypeId ] + ", ";
		}
		logger.finer( "selectQueryTotaalString: " + selectQueryTotaalString );

		final Insets insetsLabel = new Insets( 2, 50, 2, 5 );
		final Insets insetsText = new Insets( 2, 5, 2, 700 );

		// Set up the JTextField field for the overall totaal
		constraints.gridx = 0;
		constraints.gridy = rekeningTypeId + 1;
		constraints.gridwidth = 1;
		constraints.weightx = 1.0;
		constraints.fill = GridBagConstraints.NONE;
		constraints.anchor = GridBagConstraints.EAST;
		constraints.insets = insetsLabel;
		container.add( new JLabel( "Totaal:" ), constraints );

		totaalTextField = new JTextField( 10 );
		totaalTextField.setHorizontalAlignment( JTextField.RIGHT );
		totaalTextField.setEnabled( false );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.anchor = GridBagConstraints.WEST;
		constraints.insets = insetsText;
		constraints.gridwidth = 1;
		constraints.weightx = 1.0;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		container.add( totaalTextField, constraints );

		// Set up the JTextField field for the koersen datum
		constraints.gridx = 0;
		constraints.gridy += 1;
		constraints.gridwidth = 1;
		constraints.weightx = 1.0;
		constraints.fill = GridBagConstraints.NONE;
		constraints.anchor = GridBagConstraints.EAST;
		constraints.insets = insetsLabel;
		container.add( new JLabel( "Datum koersen:" ), constraints );

		totaalKoersenDatumTextField = new JTextField( 10 );
		totaalKoersenDatumTextField.setHorizontalAlignment( JTextField.RIGHT );
		totaalKoersenDatumTextField.setEnabled( false );
		constraints.gridx = GridBagConstraints.RELATIVE;
		constraints.anchor = GridBagConstraints.WEST;
		constraints.insets = insetsText;
		constraints.gridwidth = 1;
		constraints.weightx = 1.0;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		container.add( totaalKoersenDatumTextField, constraints );


		// Create waarde-datum table from waarde-datum table model
		waardeDatumTableModel = new WaardeDatumTableModel( connection, parentFrame );
		waardeDatumTableSorter = new TableSorter( waardeDatumTableModel );
		waardeDatumTable = new JTable( waardeDatumTableSorter );
		waardeDatumTableSorter.setTableHeader( waardeDatumTable.getTableHeader( ) );
		// waardeDatumTableSorter.setSortingStatus( 1, TableSorter.ASCENDING );

		waardeDatumTable.setAutoResizeMode( JTable.AUTO_RESIZE_OFF );
		waardeDatumTable.getColumnModel( ).getColumn( 0 ).setPreferredWidth( 200 );  // Rekening
		waardeDatumTable.getColumnModel( ).getColumn( 1 ).setPreferredWidth( 40 );   // Rekening Type Id
		waardeDatumTable.getColumnModel( ).getColumn( 2 ).setPreferredWidth( 110 );  // Saldo
		waardeDatumTable.getColumnModel( ).getColumn( 3 ).setPreferredWidth( 110 );  // Koers
		waardeDatumTable.getColumnModel( ).getColumn( 4 ).setPreferredWidth( 110 );  // Waarde
		waardeDatumTable.getColumnModel( ).getColumn( 5 ).setPreferredWidth( 110 );  // Mutaties aandelen
		waardeDatumTable.getColumnModel( ).getColumn( 6 ).setPreferredWidth( 110 );  // Winst aandelen
		waardeDatumTable.getColumnModel( ).getColumn( 7 ).setPreferredWidth( 110 );  // Rendement totaal
		waardeDatumTable.getColumnModel( ).getColumn( 8 ).setPreferredWidth( 60 );   // Aantal jaren
		waardeDatumTable.getColumnModel( ).getColumn( 9 ).setPreferredWidth( 110 );  // Rendement per jaar
		waardeDatumTable.getColumnModel( ).getColumn( 10 ).setPreferredWidth( 110 ); // Rendement vanaf

		// Set vertical size just enough for 20 entries
		waardeDatumTable.setPreferredScrollableViewportSize( new Dimension( 1200, 320 ) );

		// Set renderer for Double objects
		class DoubleRenderer extends JTextField implements TableCellRenderer {
			public Component getTableCellRendererComponent( JTable table,
															Object object,
															boolean isSelected,
															boolean hasFocus,
															int row, int column ) {
				switch ( column ) {
					case 2:        // Saldo
						// Get the rekening type id of this row from the table
						final int rekeningTypeId = ( Integer )waardeDatumTable.getValueAt( row, 1 );
						// Use the formatter defined for this rekening_type in table rekening_type
						this.setText( saldoDecimalFormat[ rekeningTypeId ].format( ( ( Double ) object ).doubleValue( ) ) );

						break;

					case 3:        // Koers
						// For dates before 1-1-1999, the koers is given in NLG, after 1-1-1999 in EUR or USD
						if ( totaalKoersenDatumDate.before( euroKoersenDatumDate ) ) {
							// Koers is in NLG
							this.setText( nlgDecimalFormat.format( ( ( Double ) object ).doubleValue( ) ) );
						} else {
							// Koers is in EUR or USD: get the currencyId from the table model
							if ( waardeDatumTableModel.getCurrencyId( row ) == 3 ) {
								// Koers is in USD
								this.setText( usdDecimalFormat.format( ( ( Double ) object ).doubleValue( ) ) );
							} else {
								// In all other cases the koers is in EUR
								this.setText( euroDecimalFormat.format( ( ( Double ) object ).doubleValue( ) ) );
							}
						}

						break;

					case  4:        // Waarde
					case  5:        // Mutaties aandelen
					case  6:        // Winst aandelen
						this.setText( euroDecimalFormat.format( ( ( Double ) object ).doubleValue( ) ) );
						break;
					case  7:        // Rendement totaal
					case  9:        // Rendement per jaar
					case 10:        // Rendement vanaf
						this.setText( percentDecimalFormat.format( ( ( Double ) object ).doubleValue( ) ) );
						break;
					case 8:         // Aantal jaren
						this.setText( String.format( "%.2f", ( Double )object ) );
						break;
					default:        // Unexpected column: just return the string related to the object
						logger.severe( "Unexpected column: " + column );
						this.setText( object.toString( ) );
				}

				return this;
			}
		}
		DoubleRenderer doubleRenderer = new DoubleRenderer( );
		doubleRenderer.setHorizontalAlignment( JTextField.RIGHT );
		doubleRenderer.setEnabled( false );
		final Border emptyBorder = BorderFactory.createEmptyBorder( );
		doubleRenderer.setBorder( emptyBorder );
		waardeDatumTable.setDefaultRenderer( Double.class, doubleRenderer );

		// Add table to the container
		constraints.gridx = 0;
		constraints.gridy += 1;
		constraints.gridwidth = 2;
		constraints.weightx = 1.0;
		constraints.ipadx = 40;

		// Setting weighty and fill is necessary for proper filling the frame when resized.
		constraints.weighty = 1.0;
		constraints.fill = GridBagConstraints.BOTH;
		constraints.anchor = GridBagConstraints.CENTER;
		constraints.insets = new Insets( 5, 20, 5, 20 );
		container.add( new JScrollPane( waardeDatumTable ), constraints );

		// Set up the totaal fields and waarde table for the specified date
		setupWaardeDatumTable( selectedWaardeDatumString, container );


		// Class to handle button actions
		class ButtonActionListener implements ActionListener {
			public void actionPerformed( ActionEvent actionEvent ) {
				final String actionCommandString = actionEvent.getActionCommand( );
				switch (actionCommandString)
				{
					case closeActionCommandString:
						setVisible( false );
						dispose();
						break;
					case insertActionCommandString:
						final GregorianCalendar calendar = new GregorianCalendar( );
						final Date todayDate = calendar.getTime( );
						String insertDatumString = dateFormat.format( todayDate );
						insertDatumString = ( String ) JOptionPane.showInputDialog( parentFrame,
								"Insert datum:",
								"Insert waarde datum",
								JOptionPane.PLAIN_MESSAGE,
								null,
								null,
								insertDatumString );
						logger.fine( "insertDatumString: " + insertDatumString );
						try {
							// The dateFormat is set to be not lenient, so parsing the date
							// also checks for invalid day or month.
							final Date insertDate = dateFormat.parse( insertDatumString );

							// Check for insert date in the future
							if ( insertDate.after( todayDate ) ) {
								JOptionPane.showMessageDialog( parentFrame,
										"Insert datum: " + insertDatumString +
												"\nin de toekomst niet toegestaan",
										"Insert waarde datum error",
										JOptionPane.ERROR_MESSAGE
								);
								return;
							}

							// Insert new records in waarde and totaal for the specified date
							if ( !updateWaarde( actionCommandString, insertDatumString ) ) {
								JOptionPane.showMessageDialog( parentFrame,
										"Geen insert nodig voor datum " + insertDatumString,
										"Insert waarde",
										JOptionPane.INFORMATION_MESSAGE );
							}

							// Always set up the waarde Datum combo box, the totaal fields,
							// and the waarde table for the specified date again because
							// even if the date already existed and no update was necessary,
							// this date may not be the selected date.
							waardeDatumComboBox.setupWaardeDatumComboBox( insertDatumString );
							setupWaardeDatumTable( insertDatumString, container );
						} catch ( ParseException parseException ) {
							// The exception message already shows the invalid date string
							JOptionPane.showMessageDialog( parentFrame,
									"Incorrecte insert datum syntax (yyyy-mm-dd)\n" +
											parseException.getMessage( ),
									"Insert waarde datum error",
									JOptionPane.ERROR_MESSAGE
							);
						}
						break;

					case updateActionCommandString:
						// Get the selected waarde datum
						selectedWaardeDatumString = waardeDatumComboBox.getSelectedWaardeDatumString( );

						// Check if waarde datum has been selected
						if ( ( selectedWaardeDatumString == null ) || ( selectedWaardeDatumString.isEmpty( ) ) ) {
							JOptionPane.showMessageDialog( parentFrame,
									"Geen datum geselecteerd",
									"Waarde frame error",
									JOptionPane.ERROR_MESSAGE );
							return;
						}

						// Update existing records in waarde and totaal for the selected date
						if ( updateWaarde( actionCommandString, selectedWaardeDatumString ) ) {
							// Set up the totaal fields and waarde table for the specified date
							setupWaardeDatumTable( selectedWaardeDatumString, container );
						} else {
							JOptionPane.showMessageDialog( parentFrame,
									"Geen update nodig voor datum " + selectedWaardeDatumString,
									"Update waarde",
									JOptionPane.INFORMATION_MESSAGE );
						}
						break;

					case exportActionCommandString:
						// Get the selected waarde datum
						selectedWaardeDatumString = waardeDatumComboBox.getSelectedWaardeDatumString( );

						// Check if waarde datum has been selected
						if ( ( selectedWaardeDatumString == null ) || ( selectedWaardeDatumString.isEmpty( ) ) ) {
							JOptionPane.showMessageDialog( parentFrame,
									"Geen datum geselecteerd",
									"Waarde frame error",
									JOptionPane.ERROR_MESSAGE );
							return;
						}

						exportWaarde(selectedWaardeDatumString);
						break;
				}
			}
		}
		final ButtonActionListener buttonActionListener = new ButtonActionListener( );

		JPanel buttonPanel = new JPanel( );

		final JButton insertButton = new JButton( "Insert" );
		insertButton.addActionListener( buttonActionListener );
		insertButton.setActionCommand( insertActionCommandString );
		buttonPanel.add( insertButton );

		final JButton updateButton = new JButton( "Update" );
		updateButton.addActionListener( buttonActionListener );
		updateButton.setActionCommand( updateActionCommandString );
		buttonPanel.add( updateButton );

		final JButton closeButton = new JButton( "Close" );
		closeButton.addActionListener( buttonActionListener );
		closeButton.setActionCommand( closeActionCommandString );
		buttonPanel.add( closeButton );

		final JButton exportButton = new JButton( "Export" );
		exportButton.addActionListener( buttonActionListener );
		exportButton.setActionCommand( exportActionCommandString );
		buttonPanel.add( exportButton );

		constraints.gridx = 0;
		constraints.gridy += 1;
		constraints.weightx = 0d;
		constraints.weighty = 0d;
		constraints.fill = GridBagConstraints.NONE;
		constraints.insets = new Insets( 5, 20, 20, 20 );
		container.add( buttonPanel, constraints );

		setSize( 1250, 750 );
		setLocation( x, y );
		setDefaultCloseOperation( JFrame.DISPOSE_ON_CLOSE );
		setVisible( true );
	}

	private void setupWaardeDatumTable( String waardeDatumString, Container container ) {
		// Remove the current rekening type label
		for ( JLabel rekeningTypeLabel : rekeningTypeLabelHashMap.values() ) {
			container.remove(rekeningTypeLabel);
		}
		// Remove the current rekening type totaal text field
		for ( JTextField rekeningTypeTotaalTextField : rekeningTypeTotaalTextFieldHashMap.values() ) {
			container.remove(rekeningTypeTotaalTextField);
		}

		// Get the related record for the selected date from table totaal
		try {
			Statement totaalStatement = connection.createStatement( );
			ResultSet totaalResultSet =
					totaalStatement.executeQuery( "SELECT " + selectQueryTotaalString + " totaal, datum_koersen " +
							"FROM totaal WHERE datum = '" + waardeDatumString + "'" );

			if ( !totaalResultSet.next( ) ) {
				logger.severe( "Could not get record for date " + waardeDatumString +
						" in totaal" );
				return;
			}

			GridBagConstraints constraints = new GridBagConstraints( );
			final Insets insetsLabel = new Insets( 2, 50, 2, 5 );
			final Insets insetsText = new Insets( 2, 5, 2, 700 );

			// Store the values from the totaal record in the totaal labels of the accounts
			int rekeningTypeId;
			for ( rekeningTypeId = 1; rekeningTypeId <= maximumRekeningTypeId; rekeningTypeId++ ) {
				// Get the totaal for this rekening type
				Double totaal = totaalResultSet.getDouble( rekeningTypeId );
				// Check totaal of this rekening type is larger than 0
				if (totaal != 0) {
					constraints.gridx = 0;
					constraints.gridy = rekeningTypeId + 1;
					constraints.anchor = GridBagConstraints.EAST;
					constraints.insets = insetsLabel;
					constraints.gridwidth = 1;
					constraints.weightx = 1.0;
					constraints.fill = GridBagConstraints.NONE;
					rekeningTypeLabelHashMap.put(rekeningTypeId, new JLabel(rekeningTypeString[rekeningTypeId] + ":"));
					container.add(rekeningTypeLabelHashMap.get(rekeningTypeId), constraints);

					final JTextField rekeningTypeTotaalTextField = new JTextField(euroDecimalFormat.format(totaal),10);
					rekeningTypeTotaalTextField.setHorizontalAlignment(JTextField.RIGHT);
					rekeningTypeTotaalTextField.setEnabled(false);
					constraints.gridx = GridBagConstraints.RELATIVE;
					constraints.anchor = GridBagConstraints.WEST;
					constraints.insets = insetsText;
					constraints.fill = GridBagConstraints.HORIZONTAL;
					container.add(rekeningTypeTotaalTextField, constraints);
					rekeningTypeTotaalTextFieldHashMap.put(rekeningTypeId, rekeningTypeTotaalTextField);
				}
			}

			// Store the value from the totaal record for the overall totaal
			totaalTextField.setText( euroDecimalFormat.format( totaalResultSet.getDouble( rekeningTypeId ) ) );

			// Get the date from which the koersen are taken,
			// used in DoubleRenderer for rendering Koers
			totaalKoersenDatumString = totaalResultSet.getString( rekeningTypeId + 1 );

			// Set the totaal koersen-datum text-field
			totaalKoersenDatumTextField.setText( totaalKoersenDatumString );

			container.validate();
			container.repaint();
		} catch ( SQLException sqlException ) {
			JOptionPane.showMessageDialog( parentFrame,
					sqlException.getMessage( ),
					"Show waarde datum SQL exception in totaal",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "SQLException in totaalStatement: " + sqlException.getMessage( ) );
		}

		// Convert the totaal koersen datum string to a Date object
		try {
			totaalKoersenDatumDate = dateFormat.parse( totaalKoersenDatumString );
		} catch ( ParseException parseException ) {
			logger.severe( "Totaal koersen datum parse exception: " + parseException.getMessage( ) );
			return;
		}

		// Set up the waarde datum table model for the specified date
		waardeDatumTableModel.setupWaardeDatumTableModel( waardeDatumString );

		// Set up the tableSorter again so that the TableSorter gets the new table size (# rows)
		waardeDatumTableSorter.setTableModel( waardeDatumTableModel );

		// Need to set column width again
		waardeDatumTable.getColumnModel( ).getColumn(  0 ).setPreferredWidth( 200 );  // Rekening
		waardeDatumTable.getColumnModel( ).getColumn(  1 ).setPreferredWidth(  40 );  // Rekening Type Id
		waardeDatumTable.getColumnModel( ).getColumn(  2 ).setPreferredWidth( 110 );  // Saldo
		waardeDatumTable.getColumnModel( ).getColumn(  3 ).setPreferredWidth( 110 );  // Koers
		waardeDatumTable.getColumnModel( ).getColumn(  4 ).setPreferredWidth( 110 );  // Waarde
		waardeDatumTable.getColumnModel( ).getColumn(  5 ).setPreferredWidth( 110 );  // Mutaties aandelen
		waardeDatumTable.getColumnModel( ).getColumn(  6 ).setPreferredWidth( 110 );  // Winst aandelen
		waardeDatumTable.getColumnModel( ).getColumn(  7 ).setPreferredWidth( 100 );  // Rendement totaal
		waardeDatumTable.getColumnModel( ).getColumn(  8 ).setPreferredWidth(  60 );  // Aantal jaren
		waardeDatumTable.getColumnModel( ).getColumn(  9 ).setPreferredWidth( 100 );  // Rendement per jaar
		waardeDatumTable.getColumnModel( ).getColumn( 10 ).setPreferredWidth( 100 );  // Rendement vanaf
	}


	private String updateString = null;

	private void addToUpdateString( String additionalUpdateString ) {
		if ( updateString == null ) {
			updateString = additionalUpdateString;
		} else {
			updateString += ", " + additionalUpdateString;
		}
	}


	private boolean updateWaarde( String actionCommandString,
								  String waardeDatumString ) {
		final double euroConv = 2.20371;
		boolean update = false;

		// Get the Date for the waarde datum
		Date waardeDatumDate;
		try {
			waardeDatumDate = dateFormat.parse( waardeDatumString );
		} catch ( ParseException parseException ) {
			logger.severe( "Waarde datum parse exception: " + parseException.getMessage( ) );
			return false;
		}

		// Get the waarde datum time in milliseconds
		final GregorianCalendar gregorianCalendar = new GregorianCalendar( );
		gregorianCalendar.setTime( waardeDatumDate );
		final long waardeDatumTimeInMillis = gregorianCalendar.getTimeInMillis();

		// Find nearest date in koersen table
		gregorianCalendar.add( Calendar.MONTH, -1 );
		Date minimumKoersenDatumDate = gregorianCalendar.getTime( );
		String minimumKoersenDatumString = dateFormat.format( minimumKoersenDatumDate );

		String koersenDatumString;
		try {
			Statement koersenDatumStatement = connection.createStatement( );
			ResultSet koersenDatumResultSet =
					koersenDatumStatement.executeQuery( "SELECT datum FROM koersen" +
							" WHERE datum <= '" + waardeDatumString + "'" +
							" AND datum >= '" + minimumKoersenDatumString + "'" +
							" ORDER BY datum DESC" );

			if ( !koersenDatumResultSet.next( ) ) {
				final String errorString =
						"Geen koers info gevonden tussen " + minimumKoersenDatumString +
								" en " + waardeDatumString;
				logger.severe( errorString );
				JOptionPane.showMessageDialog( parentFrame, errorString,
						actionCommandString + " waarde error",
						JOptionPane.ERROR_MESSAGE );
				return false;
			}

			koersenDatumString = koersenDatumResultSet.getString( 1 );
			logger.fine( "Datum koersen: " + koersenDatumString );
		} catch ( SQLException sqlException ) {
			JOptionPane.showMessageDialog( parentFrame,
					sqlException.getMessage( ),
					"Show waarde datum SQL exception in koersen datum",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "SQLException in koersenDatumStatement: " + sqlException.getMessage( ) );
			return false;
		}

		Date koersenDatumDate;
		try {
			koersenDatumDate = dateFormat.parse( koersenDatumString );
		} catch ( ParseException parseException ) {
			logger.severe( "Koersen datum parse exception: " + parseException.getMessage( ) );
			return false;
		}

		// Get the Date for the rendement vanaf datum
		Date rendementVanafDate;
		try {
			rendementVanafDate = dateFormat.parse( selectedRendementVanafDatumString );
		} catch ( ParseException parseException ) {
			logger.severe( "Waarde vanaf datum parse exception: " + parseException.getMessage( ) );
			return false;
		}

		// Get the rendement vanaf datum time in milliseconds
		gregorianCalendar.setTime( rendementVanafDate );
		final long waardeVanafTimeInMillis = gregorianCalendar.getTimeInMillis();

		logger.info( "Update waarde voor datum: " + waardeDatumString + ", datum koersen: " + koersenDatumString +
				", datum rendement vanaf: " + selectedRendementVanafDatumString );

		// Set up Rendement class
		Rendement rendement = new Rendement( connection,
				waardeDatumString, waardeDatumTimeInMillis,
				selectedRendementVanafDatumString, waardeVanafTimeInMillis, rendementVanafDate );

		try {
			// Selecteer alleen de actieve rekeningen op de waarde datum:
			// - de startdatum van de rekening moet voor of op de waarde datum liggen
			// - de einddatum van de rekening moet na of op de waarde datum liggen
			Statement rekeningStatement = connection.createStatement( );
			ResultSet rekeningResultSet = rekeningStatement.executeQuery( "SELECT rekening_id, rekening, type_id, " +
					"fonds, start_saldo, start_datum, currency_id, " + "rekening_type.rekening_pattern " +
					"FROM rekening " +
					"LEFT JOIN rekening_type ON rekening.type_id = rekening_type.rekening_type_id " +
					"WHERE rekening_houder_id = 1 " +
					"AND ( start_datum is null or start_datum <= '" + waardeDatumString + "' ) " +
					"AND ( eind_datum  is null or eind_datum  >= '" + waardeDatumString + "' ) " +
					"ORDER BY rekening" );

			// Set up Totaal for each rekening type
			double[] rekeningTypeTotaal = new double[ maximumRekeningTypeId + 1 ];
			for ( int rekeningTypeId = 0; rekeningTypeId <= maximumRekeningTypeId; rekeningTypeId++ ) {
				rekeningTypeTotaal[ rekeningTypeId ] = 0;
			}

			// ////////////////////////////////////
			// Loop over all entries in rekening
			// ////////////////////////////////////

			while ( rekeningResultSet.next( ) ) {
				final int rekeningId = rekeningResultSet.getInt( 1 );
				final String rekeningString = rekeningResultSet.getString( 2 );
				final int rekeningTypeId = rekeningResultSet.getInt( 3 );
				final String fonds = rekeningResultSet.getString( 4 );
				final double startSaldo = rekeningResultSet.getDouble( 5 );
				final String startDatumString = rekeningResultSet.getString( 6 );
				final int currencyId = rekeningResultSet.getInt( 7 );

				final DecimalFormat saldoDecimalFormat = new DecimalFormat( rekeningResultSet.getString( 8 ) );

				// //////////////////////////////////
				// Determine the account saldo
				// //////////////////////////////////

				double saldo = 0;

				try {
					Statement sumStatement = connection.createStatement( );
					ResultSet sumResultSet =
							sumStatement.executeQuery( "SELECT SUM( mutatie_in ), SUM( mutatie_uit )" +
									" FROM rekening_mutatie " +
									" WHERE rekening_id = " + rekeningId +
									" AND datum >= '" + startDatumString + "'" +
									" AND datum <= '" + waardeDatumString + "'" );

					if ( !sumResultSet.next( ) ) {
						logger.severe( "Could not get sum in/uit for rekening " +
								rekeningString + " in rekening_mutatie" );
						continue;
					}

					saldo = sumResultSet.getDouble( 1 ) - sumResultSet.getDouble( 2 );
				} catch ( SQLException sqlException ) {
					JOptionPane.showMessageDialog( parentFrame,
							sqlException.getMessage( ),
							"Show waarde datum SQL exception in sum",
							JOptionPane.ERROR_MESSAGE);
					logger.severe( "SQLException in sumStatement: " + sqlException.getMessage( ) );
				}

				// Process the start saldo, if present
				if ( startSaldo != 0 ) {
					// Get a Date object from the start datum string
					Date startDatumDate;
					try {
						startDatumDate = dateFormat.parse( startDatumString );
					} catch ( ParseException parseException ) {
						logger.severe( "Start datum parse exception: " + parseException.getMessage( ) );
						continue;
					}
					// Check if the start date of the account ls before the start date of the euro
					// and the account type is a money account
					if ( startDatumDate.before( euroDatumDate ) && geldRekeningTypeIds.contains( rekeningTypeId ) ) {
						// Convert the start saldo to euro, and add to the saldo
						logger.fine( "converting start saldo from NLG to EUR" );
						saldo += startSaldo / euroConv;
					} else {
						// Add the start saldo without conversion to the saldo
						saldo += startSaldo;
					}
				}

				double waarde = saldo;
				double koers = 0.0;
				double splitsFactor = 1.0;
				String koersString = "";

				// Check if the account is a stock account
				if ( aandelenRekeningTypeIds.contains( rekeningTypeId ) ) {

					// /////////////////////////////////////
					// Stock account
					// /////////////////////////////////////

					// /////////////////////////////////////////////////////////////
					// Correct the saldo for a stock split, if necessary
					// /////////////////////////////////////////////////////////////

					// If a stock was split, all mutatie_in and mutatie_uit have been
					// corrected for the split. However, the koers still has the original
					// value. So if the koersen date is before a stock-split, the amount
					// of stock has to be recalculated as before the split.

					try {
						boolean splits = false;
						Statement splitsStatement = connection.createStatement( );
						ResultSet splitsResultSet =
								splitsStatement.executeQuery( "SELECT splits_factor, splits_datum " +
										" FROM splits" +
										" WHERE rekening_id = " + rekeningId +
										" AND splits_datum > '" + koersenDatumString + "'" );

						// The stock may have been split multiple times.
						// Loop over all entries in the result set
						while ( splitsResultSet.next( ) ) {
							splits = true;
							splitsFactor *= splitsResultSet.getDouble( 1 );
							logger.fine( "Splits factor increased to " + splitsFactor +
									" for rekening " + rekeningString +
									" at splits date " + splitsResultSet.getString( 2 ) );
						}

						// Check if stock split after waarde date
						if ( splits ) {
							// Correct saldo for split in stock account
							saldo /= splitsFactor;
							logger.fine( "Saldo converted to " + saldo +
									" for rekening " + rekeningString +
									" at waarde date " + waardeDatumString );
						}
					} catch ( SQLException sqlException ) {
						JOptionPane.showMessageDialog( parentFrame,
								sqlException.getMessage( ),
								"Show waarde datum SQL exception in splits",
								JOptionPane.ERROR_MESSAGE);
						logger.severe( "SQLException in splitsStatement: " + sqlException.getMessage( ) );
					}


					// /////////////////////////////////////////////////////////////
					// Get the stock koers from the koersen table
					// /////////////////////////////////////////////////////////////

					// Before 1-1-1999 the Lucent koers is directly in NLG
					// and the USD conversion field is empty.
					// Therefore the default for the USD conversion field is 1.0
					double usDollarConv = 1.0;

					try {
						Statement koersenStatement = connection.createStatement( );
						ResultSet koersenResultSet =
								koersenStatement.executeQuery( "SELECT us_dollar, " + fonds +
										" FROM koersen" +
										" WHERE datum = '" + koersenDatumString + "'" );

						if ( !koersenResultSet.next( ) ) {
							logger.severe( "Could not get record for datum " + koersenDatumString +
									" in koersen" );
							continue;
						}

						// The USD conversion field is only present after 1-1-1999
						if ( koersenDatumDate.after( euroKoersenDatumDate ) ) {
							usDollarConv = koersenResultSet.getDouble( 1 );
						}

						koers = koersenResultSet.getDouble( 2 );
						waarde = saldo * koers;
					} catch ( SQLException sqlException ) {
						JOptionPane.showMessageDialog( parentFrame,
								sqlException.getMessage( ),
								"Show waarde datum SQL exception in koersen",
								JOptionPane.ERROR_MESSAGE);
						logger.severe( "SQLException in koersenStatement: " + sqlException.getMessage( ) );
					}


					// ////////////////////////////////////////////////////////////////
					// Handle NLG to EUR, USD to NLG to EUR, or USD to EUR conversion
					// ////////////////////////////////////////////////////////////////

					// Check the currency
					switch ( currencyId ) {
						case 2:
							// For dates before 1-1-1999, the koers is given in NLG,
							// after 1-1-1999 in EUR.
							if ( koersenDatumDate.before( euroKoersenDatumDate ) ) {
								// Koers is in NLG, therefore convert to EUR
								waarde = waarde / euroConv;
								koersString = nlgDecimalFormat.format( koers );
							} else {
								koersString = euroDecimalFormat.format( koers );
							}

							break;

						case 3:
							// For dates before 1-1-1999, the koers is given in NLG,
							// after 1-1-1999 in USD.
							if ( koersenDatumDate.before( euroKoersenDatumDate ) ) {
								// Koers is in NLG
								koersString = nlgDecimalFormat.format( koers );
							} else {
								// Koers is in USD
								koersString = usdDecimalFormat.format( koers );

								// After 1-1-1999 the koersen table contains the USD conversion field
								waarde = waarde * usDollarConv;
							}

							// For dates before 1-1-1999, the koers of US stocks is given in NLG,
							// and for dates between 1-1-1999 and 1-1-2002, the USD conversion field
							// gives the conversion to NLG. So for all dates before 1-1-2002
							// the waarde must be converted from NLG to EUR.
							// (After 1-1-2002 the USD conversion field is the conversion to EUR)
							if ( koersenDatumDate.before( euroDatumDate ) ) {
								// US stock waarde is in NLG: convert to EUR
								waarde = waarde / euroConv;
							}

							break;
					}

					// Rendement berekening
					if ( !rendement.calculateRendement( rekeningId, rekeningString, waarde, startDatumString ) ) {
						JOptionPane.showMessageDialog( parentFrame,
								"Fout bij berekenen van rendement voor rekening " + rekeningString,
								"ShowWaardeDatum",
								JOptionPane.ERROR_MESSAGE);
					}
				}

				// Update totaal for the rekening type
				rekeningTypeTotaal[ rekeningTypeId ] += waarde;

				// Get existing record in waarde, if present
				try {
					Statement waardeStatement = connection.createStatement( );
					ResultSet waardeResultSet =
							waardeStatement.executeQuery( "SELECT saldo, koers, waarde, mutaties_aandelen, winst_aandelen," +
									" rendement, rendement_totaal, aantal_jaren, rendement_per_jaar, rendement_vanaf" +
									" FROM waarde " +
									" WHERE rekening_id = " + rekeningId +
									" AND datum = '" + waardeDatumString + "'" );

					if ( waardeResultSet.next( ) ) {
						// Record for this rekening at this date exist, so update this record.

						// Clear the string used for assembling the update query
						updateString = null;

						String infoString =
								"\nUpdate tabel waarde voor datum: " + waardeDatumString +
										", rekening: " + rekeningString;

						final double saldoWaardeTable = waardeResultSet.getDouble( 1 );
						if ( Math.abs( saldo - saldoWaardeTable ) > 0.01 ) {
							// Truncate on 5 decimals, to avoid data truncation error in SQL update
							// Zie: http://docs.oracle.com/javase/6/docs/api/java/math/BigDecimal.html
							// Scale is the number of digits to the right of the decimal point
							BigDecimal bigDecimal = new BigDecimal( saldo );
							String saldoConverted = bigDecimal.setScale( 5, RoundingMode.HALF_UP ).toString( );
							addToUpdateString( "saldo = " + saldoConverted );
							infoString += "\nsaldo:  " + saldoDecimalFormat.format( saldoWaardeTable ) +
									"  ->  " + saldoDecimalFormat.format( saldo ) +
									"  (Δ  " + saldoDecimalFormat.format( saldo - saldoWaardeTable ) +
									")";
						}

						final double waardeWaardeTable = waardeResultSet.getDouble( 3 );
						if ( Math.abs( waarde - waardeWaardeTable ) > 0.01 ) {
							// Truncate on 2 decimals, to avoid data truncation error in SQL update
							// Zie: http://docs.oracle.com/javase/6/docs/api/java/math/BigDecimal.html
							// Scale is the number of digits to the right of the decimal point
							BigDecimal bigDecimal = new BigDecimal( waarde );
							String waardeConverted = bigDecimal.setScale( 2, RoundingMode.HALF_UP ).toString( );
							addToUpdateString( "waarde = " + waardeConverted );
							infoString += "\nwaarde:  " + euroDecimalFormat.format( waardeWaardeTable ) +
									"  ->  " + euroDecimalFormat.format( waarde ) +
									"  (Δ  " + euroDecimalFormat.format( waarde - waardeWaardeTable ) + ")";
						}

						// Check if the account is a stock account
						if ( aandelenRekeningTypeIds.contains( rekeningTypeId ) ) {
							// Stock account

							final double koersWaardeTable = waardeResultSet.getDouble( 2 );
							if ( Math.abs( koers - koersWaardeTable ) > 0.01 ) {
								addToUpdateString( "koers = " + koers );
								infoString += "\nkoers:  " + koersWaardeTable + "  ->  " + koersString +
										"  (Δ  " + ( koers - koersWaardeTable ) + ")";
							}

							final double mutatieAandelenWaardeTable = waardeResultSet.getDouble( 4 );
							double mutatieAandelenSom = rendement.getMutatieAandelenSom( );
							if ( Math.abs( mutatieAandelenSom - mutatieAandelenWaardeTable ) > 0.02 ) {
								addToUpdateString( "mutaties_aandelen = " + mutatieAandelenSom );
								infoString += "\nmutaties:  " + euroDecimalFormat.format( mutatieAandelenWaardeTable ) +
										"  ->  " + euroDecimalFormat.format( mutatieAandelenSom ) +
										"  (Δ  " + euroDecimalFormat.format( mutatieAandelenSom - mutatieAandelenWaardeTable ) +
										")";
							}

							final double winstAandelenWaardeTable = waardeResultSet.getDouble( 5 );
							double winstAandelen = rendement.getWinstAandelen( );
							if ( Math.abs( winstAandelen - winstAandelenWaardeTable ) > 0.02 ) {
								addToUpdateString( "winst_aandelen = " + winstAandelen );
								infoString += "\nwinst aandelen:  " + euroDecimalFormat.format( winstAandelenWaardeTable ) +
										"  ->  " + euroDecimalFormat.format( winstAandelen ) +
										"  (Δ  " + euroDecimalFormat.format( winstAandelen - winstAandelenWaardeTable ) +
										")";
							}

							final double rendementTotaalWaardeTable = waardeResultSet.getDouble( 7 );
							double rendementTotaal = rendement.getRendementTotaal( );
							if ( Math.abs( rendementTotaal - rendementTotaalWaardeTable ) > 0.0001 ) {
								// Truncate on 4 decimals, to avoid data truncation error in SQL update
								// Zie: http://docs.oracle.com/javase/6/docs/api/java/math/BigDecimal.html
								// Scale is the number of digits to the right of the decimal point
								BigDecimal bigDecimal = new BigDecimal( rendementTotaal );
								String rendementTotaalConverted = bigDecimal.setScale( 4, RoundingMode.HALF_UP ).toString( );

								addToUpdateString( "rendement_totaal = " + rendementTotaalConverted );
								infoString += "\nrendement totaal:  " + percentDecimalFormat.format( rendementTotaalWaardeTable ) +
										"  ->  " + percentDecimalFormat.format( rendementTotaal ) +
										"  (Δ  " + percentDecimalFormat.format( rendementTotaal - rendementTotaalWaardeTable ) +
										")";
							}

							final double aantalJarenWaardeTable = waardeResultSet.getDouble( 8 );
							double aantalJaren = rendement.getAantalJaren( );
							if ( Math.abs( aantalJaren - aantalJarenWaardeTable ) > 0.01 ) {
								// Truncate on 2 decimals, to avoid data truncation error in SQL update
								// Zie: http://docs.oracle.com/javase/6/docs/api/java/math/BigDecimal.html
								// Scale is the number of digits to the right of the decimal point
								BigDecimal bigDecimal = new BigDecimal( aantalJaren );
								String aantalJarenConverted = bigDecimal.setScale( 2, RoundingMode.HALF_UP ).toString( );

								addToUpdateString( "aantal_jaren = " + aantalJarenConverted );
								infoString += "\naantal jaren:  " + String.format( "%.2f", aantalJarenWaardeTable ) +
										"  ->  " + String.format( "%.2f", aantalJaren ) +
										"  (Δ  " + String.format( "%.2f", ( aantalJaren - aantalJarenWaardeTable ) ) +
										")";
							}

							final double rendementPerJaarWaardeTable = waardeResultSet.getDouble( 9 );
							double rendementPerJaar = rendement.getRendementPerJaar( );
							if ( Math.abs( rendementPerJaar - rendementPerJaarWaardeTable ) > 0.0001 ) {
								// Truncate on 4 decimals, to avoid data truncation error in SQL update
								// Zie: http://docs.oracle.com/javase/6/docs/api/java/math/BigDecimal.html
								// Scale is the number of digits to the right of the decimal point
								BigDecimal bigDecimal = new BigDecimal( rendementPerJaar );
								String rendementPerJaarConverted = bigDecimal.setScale( 4, RoundingMode.HALF_UP ).toString( );

								addToUpdateString( "rendement_per_jaar = " + rendementPerJaarConverted );
								infoString += "\nrendement per jaar:  " + percentDecimalFormat.format( rendementPerJaarWaardeTable ) +
										"  ->  " + percentDecimalFormat.format( rendementPerJaar ) +
										"  (Δ  " + percentDecimalFormat.format( rendementPerJaar - rendementPerJaarWaardeTable ) +
										")";
							}

							final double rendementVanafWaardeTable = waardeResultSet.getDouble( 10 );
							double rendementVanaf = rendement.getRendementVanaf( );
							if ( Math.abs( rendementVanaf - rendementVanafWaardeTable ) > 0.0001 ) {
								// Truncate on 4 decimals, to avoid data truncation error in SQL update
								// Zie: http://docs.oracle.com/javase/6/docs/api/java/math/BigDecimal.html
								// Scale is the number of digits to the right of the decimal point
								BigDecimal bigDecimal = new BigDecimal( rendementVanaf );
								String rendementVanafConverted = bigDecimal.setScale( 4, RoundingMode.HALF_UP ).toString( );

								addToUpdateString( "rendement_vanaf = " + rendementVanafConverted );
								infoString += "\nrendement vanaf:  " + percentDecimalFormat.format( rendementVanafWaardeTable ) +
										"  ->  " + percentDecimalFormat.format( rendementVanaf ) +
										"  (Δ  " + percentDecimalFormat.format( rendementVanaf - rendementVanafWaardeTable ) +
										")";
							}
						}

						// Check if update is necessary
						if ( updateString == null ) {
							logger.info( "Geen update nodig in tabel waarde voor rekening " + rekeningString );
							// Go to the next rekening, if any
							continue;
						}

						updateString = "UPDATE waarde SET " + updateString  +
								" WHERE datum = '" + waardeDatumString + "' AND rekening_id = " + rekeningId;
						logger.info( infoString + "\n" + "updateString: " + updateString + "\n" );

						JOptionPane.showMessageDialog( parentFrame, infoString,
								"Update waarde",
								JOptionPane.INFORMATION_MESSAGE );

						// Update the record in waarde
						try {
							final Statement updateStatement = connection.createStatement( );
							if ( updateStatement.executeUpdate( updateString ) != 1 ) {
								logger.severe( "Could not update in waarde" );
							} else {
								update = true;
							}
						} catch ( SQLException sqlException ) {
							JOptionPane.showMessageDialog( parentFrame,
									sqlException.getMessage( ),
									"Show waarde datum SQL exception in update",
									JOptionPane.ERROR_MESSAGE);
							logger.severe( "SQLException in updateStatement: " + sqlException.getMessage( ) );
						}

					} else if ( actionCommandString.equals( updateActionCommandString ) ) {
						logger.severe( "Could not get record in table waarde for rekening " + rekeningString +
								" and date " + waardeDatumString );
						continue;
					} else {
						// Datum not found, and action command is not update
						// Insert new record in table waarde

						String insertString = "INSERT INTO waarde SET datum = '" + waardeDatumString +
								"', rekening_id = " + rekeningId +
								", saldo = " + saldo +
								", waarde = " + waarde;

						String infoString = "\nInsert record in tabel waarde voor datum: " + waardeDatumString +
								", rekening: " + rekeningString +
								"\nsaldo:  " + saldoDecimalFormat.format( saldo ) +
								"\nwaarde:  " + euroDecimalFormat.format( waarde );

						// Check if the account is a stock account
						if ( aandelenRekeningTypeIds.contains( rekeningTypeId ) ) {
							// Stock account
							double mutatieAandelenSom = rendement.getMutatieAandelenSom( );
							double winstAandelen = rendement.getWinstAandelen( );
							double rendementTotaal = rendement.getRendementTotaal( );
							double aantalJaren = rendement.getAantalJaren( );
							double rendementPerJaar = rendement.getRendementPerJaar( );
							double rendementVanaf = rendement.getRendementVanaf( );
							insertString += ", koers = " + koers +
									", mutaties_aandelen = " + mutatieAandelenSom +
									", winst_aandelen = " + winstAandelen +
									", rendement_totaal = " + rendementTotaal +
									", aantal_jaren = " + aantalJaren +
									", rendement_per_jaar = " + rendementPerJaar +
									", rendement_vanaf = " + rendementVanaf;
							infoString += "\nkoers:  " + koersString +
									"\nmutaties aandelen som:  " + euroDecimalFormat.format( mutatieAandelenSom ) +
									"\nwinst aandelen:  " + euroDecimalFormat.format( winstAandelen ) +
									"\nrendement totaal:  " + percentDecimalFormat.format( rendementTotaal ) +
									"\naantal jaren:  " + String.format( "%.2f", aantalJaren ) +
									"\nrendement per jaar:  " + percentDecimalFormat.format( rendementPerJaar ) +
									"\nrendement vanaf:  " + percentDecimalFormat.format( rendementVanaf );
						}

						logger.info( infoString + "\n" + "insertString: " + insertString + "\n" );

						JOptionPane.showMessageDialog( parentFrame, infoString,
								"Insert waarde",
								JOptionPane.INFORMATION_MESSAGE );

						// Insert the record in waarde
						try {
							final Statement insertStatement = connection.createStatement( );
							if ( insertStatement.executeUpdate( insertString ) != 1 ) {
								logger.severe( "Could not insert in waarde" );
							} else {
								update = true;
							}
						} catch ( SQLException sqlException ) {
							JOptionPane.showMessageDialog( parentFrame,
									sqlException.getMessage( ),
									"Show waarde datum SQL exception in insert",
									JOptionPane.ERROR_MESSAGE);
							logger.severe( "SQLException in insertStatement: " + sqlException.getMessage( ) );
						}
					}
				} catch ( SQLException sqlException ) {
					JOptionPane.showMessageDialog( parentFrame,
							sqlException.getMessage( ),
							"Show waarde datum SQL exception in waarde",
							JOptionPane.ERROR_MESSAGE);
					logger.severe( "SQLException in waardeStatement: " + sqlException.getMessage( ) );
				}
			}

			// Get the totaal over all rekening types
			double totaal = 0;
			for ( int rekeningTypeId = 1; rekeningTypeId <= maximumRekeningTypeId; rekeningTypeId++ ) {
				totaal += rekeningTypeTotaal[ rekeningTypeId ];
			}

			// Get existing record in totaal, if present
			try {
				Statement totaalStatement = connection.createStatement( );
				ResultSet totaalResultSet =
						totaalStatement.executeQuery( "SELECT " + selectQueryTotaalString +
								" totaal, rendement_vanaf_datum " +
								"FROM totaal WHERE datum = '" + waardeDatumString + "'" );

				if ( totaalResultSet.next( ) ) {
					// Record in totaal for this date exist, so update this record.

					// Clear the string used for assembling the update query
					updateString = null;

					String infoString = "\nUpdate tabel totaal voor datum: " + waardeDatumString;

					// Loop over the rekening types
					int rekeningTypeId;
					for ( rekeningTypeId = 1; rekeningTypeId <= maximumRekeningTypeId; rekeningTypeId++ ) {
						// Compare the calculated totaal for this rekening type with the value from table totaal
						final double rekeningTypeTotaalTable = totaalResultSet.getDouble( rekeningTypeId );
						final double rekeningTypeTotaalUpdate = Math.round( 100.0 * rekeningTypeTotaal[ rekeningTypeId ] ) / 100.0;
						logger.fine( rekeningTypeString[ rekeningTypeId ] + ": table=" + rekeningTypeTotaalTable + ", Update=" + rekeningTypeTotaalUpdate );
						if ( Math.abs( rekeningTypeTotaalUpdate - rekeningTypeTotaalTable ) > 0.01 ) {
							// Difference found: update record in table
							addToUpdateString( rekeningTypeTotaalFieldString[ rekeningTypeId ] +
									" = " + rekeningTypeTotaalUpdate );
							infoString += "\n" + rekeningTypeString[ rekeningTypeId ] + ":  " + euroDecimalFormat.format( rekeningTypeTotaalTable ) +
									"  ->  " + euroDecimalFormat.format( rekeningTypeTotaalUpdate ) +
									"  (Δ  " + euroDecimalFormat.format( rekeningTypeTotaalUpdate - rekeningTypeTotaalTable ) +
									")";
						}
					}

					// Compare the value from the totaal record for the overall totaal
					final double totaalTable = totaalResultSet.getDouble( rekeningTypeId );
					final double totaalUpdate = Math.round( 100.0 * totaal ) / 100.0;

					if ( Math.abs( totaalUpdate - totaalTable ) > 0.01 ) {
						// Difference found: update record in table
						addToUpdateString( "totaal = " + totaalUpdate );
						infoString += "\ntotaal:  " + euroDecimalFormat.format( totaalTable ) +
								"  ->  " + euroDecimalFormat.format( totaalUpdate ) +
								"  (Δ  " + euroDecimalFormat.format( totaalUpdate - totaalTable ) +
								")";
					}

					// Get the rendement vanaf datum
					final String rendementVanafDatumTable = totaalResultSet.getString( rekeningTypeId + 1 );
					if ( ( rendementVanafDatumTable == null ) ||
							!rendementVanafDatumTable.equals( selectedRendementVanafDatumString ) ) {
						// Difference in rendement vanaf datum: update record in table
						addToUpdateString( "rendement_vanaf_datum = '" + selectedRendementVanafDatumString + "'" );
						infoString += "\nrendement vanaf datum:  " + rendementVanafDatumTable +
								"  ->  " + selectedRendementVanafDatumString;
					}

					// Check if update is necessary
					if ( updateString == null ) {
						logger.info( "Geen update nodig in tabel totaal voor datum " + waardeDatumString );

						// Ready
						return update;
					}

					updateString = "UPDATE totaal SET " + updateString;
					updateString += " WHERE datum = '" + waardeDatumString + "'";

					logger.info( infoString + "\n" + "updateString: " + updateString + "\n" );

					JOptionPane.showMessageDialog( parentFrame, infoString,
							"Update totaal",
							JOptionPane.INFORMATION_MESSAGE );

					// Update the record in totaal
					try {
						final Statement updateStatement = connection.createStatement( );
						if ( updateStatement.executeUpdate( updateString ) != 1 ) {
							logger.severe( "Could not update in totaal" );
						} else {
							// Ready
							update = true;
						}
					} catch ( SQLException sqlException ) {
						JOptionPane.showMessageDialog( parentFrame,
								sqlException.getMessage( ),
								"Show waarde datum SQL exception in update",
								JOptionPane.ERROR_MESSAGE);
						logger.severe( "SQLException in updateStatement: " + sqlException.getMessage( ) );
					}
				} else if ( actionCommandString.equals( updateActionCommandString ) ) {
					logger.severe( "Could not get record in table totaal for date " + waardeDatumString );

					// Ready
					return update;
				} else {
					// Datum not found, and action command is not update
					// Insert new record in table totaal
					String insertString = "INSERT INTO totaal SET datum = '" + waardeDatumString +
							"', datum_koersen = '" + koersenDatumString + "'";
					String infoString = "\nInsert record in tabel totaal voor datum: " + waardeDatumString;

					// Loop over the rekening types
					int rekeningTypeId;
					for ( rekeningTypeId = 1; rekeningTypeId <= maximumRekeningTypeId; rekeningTypeId++ ) {
						// Insert the totaal for this rekening type
						insertString += ", " + rekeningTypeTotaalFieldString[ rekeningTypeId ] +
								" = " + rekeningTypeTotaal[ rekeningTypeId ];
						infoString += "\n" + rekeningTypeString[ rekeningTypeId ] + ":  " +
								euroDecimalFormat.format( rekeningTypeTotaal[ rekeningTypeId ] );
					}

					// Insert the value for the overall totaal
					insertString += ", totaal = " + totaal;
					infoString += "\ntotaal:  " + euroDecimalFormat.format( totaal );

					// Insert the selected rendement vanaf datum
					insertString += ", rendement_vanaf_datum = '" + selectedRendementVanafDatumString + "'";
					infoString += "\nrendement vanaf datum:  " + selectedRendementVanafDatumString;

					logger.info( infoString + "\n" + "insertString: " + insertString + "\n" );

					JOptionPane.showMessageDialog( parentFrame, infoString, "Insert totaal",
							JOptionPane.INFORMATION_MESSAGE );

					// Insert the record in totaal
					try {
						final Statement insertStatement = connection.createStatement( );
						if ( insertStatement.executeUpdate( insertString ) != 1 ) {
							logger.severe( "Could not insert in waarde" );
						} else {
							// Ready
							update = true;
						}
					} catch ( SQLException sqlException ) {
						JOptionPane.showMessageDialog( parentFrame,
								sqlException.getMessage( ),
								"Show waarde datum SQL exception in insert",
								JOptionPane.ERROR_MESSAGE);
						logger.severe( "SQLException in insertStatement: " + sqlException.getMessage( ) );
					}
				}
			} catch ( SQLException sqlException ) {
				JOptionPane.showMessageDialog( parentFrame,
						sqlException.getMessage( ),
						"Show waarde datum SQL exception in totaal",
						JOptionPane.ERROR_MESSAGE);
				logger.severe( "SQLException in totaalStatement: " + sqlException.getMessage( ) );
			}
		} catch ( SQLException sqlException ) {
			JOptionPane.showMessageDialog( parentFrame,
					sqlException.getMessage( ),
					"Show waarde datum SQL exception in rekening",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "SQLException in rekeningStatement: " + sqlException.getMessage( ) );
		}

		return update;
	}

	private void exportWaarde(String selectedWaardeDatumString) {
		try {
			final String fileName = "/Users/cvengelen/Documents/Financien/WaardeDatum_" + selectedWaardeDatumString + ".csv";
			FileWriter fileWriter = new FileWriter(fileName);
			PrintWriter printWriter = new PrintWriter(fileWriter);

			// Print header
			printWriter.printf("%s;%s\n", "Rekenng", "Waarde");

			double rekeningTypeTotaal = 0.0;
			double totaal = 0.0;
			for (int rekeningTypeId = 1; rekeningTypeId <= 10; rekeningTypeId++) {
				for (int rekening = 0; rekening < waardeDatumTableModel.getRowCount(); rekening++) {
					double waarde = ((Double) (waardeDatumTableModel.getValueAt(rekening, 4)));
					if (waarde <= 0.0) continue;

					if ((Integer)(waardeDatumTableModel.getValueAt(rekening, 1)) != rekeningTypeId) continue;

					printWriter.printf("%s;%.2f\n", waardeDatumTableModel.getValueAt(rekening, 0), waarde);
					rekeningTypeTotaal += waarde;
					totaal += waarde;
				}

				if (rekeningTypeTotaal > 0.0) {
					printWriter.printf("Totaal %s;%.2f\n", rekeningTypeString[rekeningTypeId], rekeningTypeTotaal);
					printWriter.print(";\n");
				}
				rekeningTypeTotaal = 0.0;
			}

			printWriter.printf("Totaal;%.2f\n", totaal);

			printWriter.flush();
			fileWriter.close();

			JOptionPane.showMessageDialog(this,
					"Successfully exported waarde to file " + fileName,
					"Export waarde datum",
					JOptionPane.INFORMATION_MESSAGE );
		}
		catch (IOException ioException ) {
			JOptionPane.showMessageDialog( parentFrame,
					ioException.getMessage( ),
					"Show waarde datum IO exception",
					JOptionPane.ERROR_MESSAGE);
			logger.severe( "IOException: " + ioException.getMessage( ) );
		}
	}
}
