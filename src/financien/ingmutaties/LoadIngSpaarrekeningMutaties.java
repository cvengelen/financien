package financien.ingmutaties;

import javax.swing.*;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.filechooser.FileFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Frame to load downloaded ING Spaarrekening mutaties into the financien database.
 * @author Chris van Engelen
 */
public class LoadIngSpaarrekeningMutaties extends JInternalFrame {
	private final Logger logger = Logger.getLogger( LoadIngSpaarrekeningMutaties.class.getCanonicalName( ) );
	private File ingSpaarrekeningMutatieDataFile;
	private final JLabel ingSpaarrekeningMutatieDataFileLabel = new JLabel( );
	private final JButton okButton = new JButton( "OK" );
	private final JButton selectFileButton = new JButton( "Select other file" );

	public LoadIngSpaarrekeningMutaties(String password, int x, int y) {
		super("Load ING Spaarrekening mutaties", false, true, true, true);

		class CsvFilenameFilter implements FilenameFilter {
			public boolean accept( File directory, String filenameString ) {
				Matcher fileNameMatcher = Pattern.compile( "Alle_spaarrekeningen.*\\.csv" ).matcher( filenameString );
				return fileNameMatcher.find( );
			}
		}

		// Find the last modified file in the directory with downloaded ING Spaarrekening mutatie data files
		final String ingSpaarrekeningMutatieDataDirectoryString = "/Users/cvengelen/Downloads";
		File ingMutatieDataDirectoryFile = new File( ingSpaarrekeningMutatieDataDirectoryString );
		String[ ] filenameStringArray = ingMutatieDataDirectoryFile.list( new CsvFilenameFilter( ) );
		if ( ( filenameStringArray == null ) || ( filenameStringArray.length == 0 ) ) {
			System.err.println("Geen ING Spaarrekening mutatie data files gevonden in " + ingSpaarrekeningMutatieDataDirectoryString);
			JOptionPane.showMessageDialog(this,
					"Geen ING Spaarrekening mutatie data files gevonden in " + ingSpaarrekeningMutatieDataDirectoryString,
					"Load ING Spaarrekening mutaties error",
					JOptionPane.ERROR_MESSAGE);
			dispose();
			return;
		}

		SortedMap< Long, File > filenameMap = new TreeMap<>( );
		for ( String filenameString:  filenameStringArray ) {
			File ingSpaarrekeningMutatieDataFile = new File( ingSpaarrekeningMutatieDataDirectoryString + "/" + filenameString );
			filenameMap.put( ingSpaarrekeningMutatieDataFile.lastModified( ), ingSpaarrekeningMutatieDataFile );
		}
		ingSpaarrekeningMutatieDataFile = filenameMap.get( filenameMap.lastKey( ) );
		logger.info( "Last modified file: " + ingSpaarrekeningMutatieDataFile.getName( ) );
		ingSpaarrekeningMutatieDataFileLabel.setText( ingSpaarrekeningMutatieDataFile.getName( ) );

		class CsvFileFilter extends FileFilter {
			public boolean accept( File file ) {
				//Accept directories, and comma separated value files only
				if ( file.isDirectory( ) ) {
					return true;
				}

				String fileNameString = file.getName( );
				Matcher fileNameMatcher = Pattern.compile( "Alle_spaarrekeningen.*\\.csv" ).matcher( fileNameString );
				return fileNameMatcher.find( );
			}

			public String getDescription() {
				return "ING export files";
			}
		}

		final JFileChooser loadIngSpaarrekeningMutatieDataFileChooser = new JFileChooser( ingSpaarrekeningMutatieDataDirectoryString );

		loadIngSpaarrekeningMutatieDataFileChooser.setFileFilter( new CsvFileFilter( ) );
		loadIngSpaarrekeningMutatieDataFileChooser.setFileSelectionMode( JFileChooser.FILES_ONLY );
		loadIngSpaarrekeningMutatieDataFileChooser.setDialogType( JFileChooser.OPEN_DIALOG );

		// When the JFileChooser dialog is opened with showOpenDialog, a bug in the underlying Swing/Aqua code
		// sets the selected file back to null. See AquaFileChooserUI.SelectionListener.valueChanged,
		// which calls JFileChooser.setSelectedFile with a null value:   var4.setSelectedFile(var2);
		// Therefore, the AncestorListener is used to set the selected file after the JFileChooser window has been opened.
		loadIngSpaarrekeningMutatieDataFileChooser.addAncestorListener( new AncestorListener() {
			@Override
			public void ancestorAdded( AncestorEvent event ) {
				loadIngSpaarrekeningMutatieDataFileChooser.setSelectedFile( ingSpaarrekeningMutatieDataFile );
			}

			@Override
			public void ancestorRemoved( AncestorEvent event ) { }

			@Override
			public void ancestorMoved( AncestorEvent event ) { }
		} );

		// Use the grid bag layout manager
		final Container container = getContentPane( );
		container.setLayout( new GridBagLayout( ) );
		final GridBagConstraints constraints = new GridBagConstraints( );

		final JPanel filePanel = new JPanel( );
		final JLabel filePrefix = new JLabel( "ING export file:" );
		final Font dialogFont = new Font( "Dialog", Font.BOLD, 12 );
		filePrefix.setFont( dialogFont );
		filePanel.add( filePrefix, constraints );
		ingSpaarrekeningMutatieDataFileLabel.setFont( dialogFont );
		filePanel.add( ingSpaarrekeningMutatieDataFileLabel, constraints );

		constraints.insets = new Insets( 15, 15, 5, 15 );
		constraints.gridx = 0;
		constraints.gridy = 0;
		constraints.anchor = GridBagConstraints.CENTER;
		constraints.weightx = 1d;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		container.add( filePanel, constraints );

		final JButton cancelButton = new JButton( "Cancel" );
		cancelButton.addActionListener( ( ActionEvent actionEvent ) -> {
			logger.fine( "event: " + actionEvent.getActionCommand( ) );
			if ( actionEvent.getActionCommand().equals( "Cancel" ) ) {
				dispose( );
			}
		} );

		selectFileButton.addActionListener( ( ActionEvent actionEvent ) -> {
			logger.fine( "event: " + actionEvent.getActionCommand( ) );
			if ( actionEvent.getActionCommand().equals( "Select other file" ) ) {
				okButton.setEnabled( false );
				selectFileButton.setEnabled( false );

				// Set the selected file to null, to make sure that there is a change in selected file
				// when the selected file is set in the AncestorListener.
				loadIngSpaarrekeningMutatieDataFileChooser.setSelectedFile( null );

				if ( loadIngSpaarrekeningMutatieDataFileChooser.showOpenDialog( this ) == JFileChooser.APPROVE_OPTION ) {
					ingSpaarrekeningMutatieDataFile = loadIngSpaarrekeningMutatieDataFileChooser.getSelectedFile( );
					ingSpaarrekeningMutatieDataFileLabel.setText( ingSpaarrekeningMutatieDataFile.getName( ) );
					logger.info( "Selected file: " + ingSpaarrekeningMutatieDataFile.getName( ) );
				}
				okButton.setEnabled( true );
				selectFileButton.setEnabled( true );
				getRootPane( ).setDefaultButton( okButton );
				okButton.requestFocusInWindow();
			}
		} );

		okButton.addActionListener( ( ActionEvent actionEvent ) -> {
		  logger.fine( "event: " + actionEvent.getActionCommand( ) );
			if ( actionEvent.getActionCommand().equals( "OK" ) ) {
				int exitStatus = 0;
				String[ ] loadIngSpaarrekeningMutatieDataCmdArray = { "/Users/cvengelen/bin/load-ing-spaarrekening-mutatie-data",
						"-f", ingSpaarrekeningMutatieDataFile.getAbsolutePath( ), "-p", password };
				String loadIngSpaarrekeningMutatieDataCmd = String.join( " ", loadIngSpaarrekeningMutatieDataCmdArray );
				logger.info( "Executing command: " + loadIngSpaarrekeningMutatieDataCmd );
				try ( Process process = Runtime.getRuntime( ).exec( loadIngSpaarrekeningMutatieDataCmdArray ) ) {
					// The thread must wait for the process to finish
					exitStatus = process.waitFor( );
					logger.info( "Process exit status: " + exitStatus );
					if ( exitStatus != 0 ) {
						System.err.println( "Error in executing " + loadIngSpaarrekeningMutatieDataCmd );
						JOptionPane.showMessageDialog( this,
								"Error in executing " + loadIngSpaarrekeningMutatieDataCmd,
								"Load ING Spaarrekening mutaties error",
								JOptionPane.ERROR_MESSAGE );
					}
					else {
						JOptionPane.showMessageDialog( this,
													   "Successfully loaded ING Spaarrekening mutatie data",
													   "Load ING Spaarrekening mutaties",
													   JOptionPane.INFORMATION_MESSAGE );
					}
				} catch ( InterruptedException | IOException exception ) {
					logger.severe( exception.getMessage( ) );
					JOptionPane.showMessageDialog( this,
							"Exception when executing " + loadIngSpaarrekeningMutatieDataCmd + ": " + exception.getMessage(),
							"Load ING Spaarrekening mutaties exception",
							JOptionPane.ERROR_MESSAGE );
				}
				dispose( );
			}
		} );

		final JPanel buttonPanel = new JPanel( );
		buttonPanel.add( okButton );
		buttonPanel.add( selectFileButton );
		buttonPanel.add( cancelButton );

		constraints.insets = new Insets( 5, 15, 15, 15 );
		constraints.gridx = 0;
		constraints.gridy = 1;
		container.add( buttonPanel, constraints );

		setSize( 600, 150 );
		setLocation(x, y);
		setDefaultCloseOperation( JFrame.DISPOSE_ON_CLOSE );
		getRootPane( ).setDefaultButton( okButton );
		setVisible(true);
	}
}
