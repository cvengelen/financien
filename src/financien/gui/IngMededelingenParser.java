package financien.gui;

import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Claas to parse the mededelingen in de ING-mutatie data
 * @author Chris van Engelen
 */
public class IngMededelingenParser {
	private final String mutatieMededelingenStrippedString;

	public IngMededelingenParser( final String mutatieMededelingenString ) {
		final Logger logger = Logger.getLogger( "financien.gui.IngMededelingenParser" );
		logger.fine( "mutatieMededelingenString : " + mutatieMededelingenString );

		// Mededelingen met naam, omschrijving, IBAN (soms), kenmerk, doorlopende incasso (soms), en valutadatum
		// Naam, omschrijving, (IBAN)?, kenmerk, (Doorlopende incasso)?, (Valutadatum)?
		Pattern mutatieMededelingenPattern = Pattern.compile( ".*Naam:(.*?)Omschrijving:(.*?)(?:IBAN:.*?)?(Kenmerk:.*?)(?:Doorlopende incasso )?(?:Valutadatum:.*?)?" );
		Matcher mutatieMededelingenMatcher = mutatieMededelingenPattern.matcher( mutatieMededelingenString );
		logger.finer( "mutatieMededelingenMatcher: " + mutatieMededelingenMatcher + ", count:" + mutatieMededelingenMatcher.groupCount( ) );
		if ( mutatieMededelingenMatcher.matches( ) ) {
			// Gebruik de omschrijving (groep 2) en het kenmerk (groep 3)
			mutatieMededelingenStrippedString = mutatieMededelingenMatcher.group( 2 ).trim( ) + "; " + mutatieMededelingenMatcher.group( 3 ).trim( );
			logger.fine( "match 1, naam: " + mutatieMededelingenMatcher.group( 1 ).trim( ) + " omschrijving, kenmerk: " + mutatieMededelingenStrippedString );
			return;
		}

		// Mededelingen met naam, omschrijving, IBAN (soms), doorlopende incasso (soms), en valutadatum
		// Naam, omschrijving, (IBAN)?, (Doorlopende incasso)?, (Valutadatum)?
		mutatieMededelingenPattern = Pattern.compile( ".*Naam:(.*?)Omschrijving:(.*?)(?:IBAN:.*?)?(?:Doorlopende incasso )?(?:Valutadatum:.*?)" );
		mutatieMededelingenMatcher = mutatieMededelingenPattern.matcher( mutatieMededelingenString );
		logger.finer( "mutatieMededelingenMatcher: " + mutatieMededelingenMatcher + ", count:" + mutatieMededelingenMatcher.groupCount( ) );
		if ( mutatieMededelingenMatcher.matches( ) ) {
			// Gebruik alleen de omschrijving (groep 2)
			mutatieMededelingenStrippedString = mutatieMededelingenMatcher.group( 2 ).trim( );
			logger.fine( "match 2, naam: " + mutatieMededelingenMatcher.group( 1 ).trim( ) + " omschrijving: " + mutatieMededelingenStrippedString );
			return;
		}

		// Mededelingen met naam, kenmerk, omschrijving, IBAN (soms), doorlopende incasso (soms), en valutadatum
		// Naam, kenmerk, omschrijving, (IBAN)?, (Doorlopende incasso)?, (Valutadatum)?
		mutatieMededelingenPattern = Pattern.compile( ".*Naam:(.*?)(Kenmerk:.*?)Omschrijving:(.*?)(?:IBAN:.*?)?(?:Doorlopende incasso )?(?:Valutadatum:.*?)" );
		mutatieMededelingenMatcher = mutatieMededelingenPattern.matcher( mutatieMededelingenString );
		logger.finer( "mutatieMededelingenMatcher: " + mutatieMededelingenMatcher + ", count:" + mutatieMededelingenMatcher.groupCount( ) );
		if ( mutatieMededelingenMatcher.matches( ) ) {
			// Gebruik de omschrijving (hier groep 3) en het kenmerk (hier groep 2)
			mutatieMededelingenStrippedString = mutatieMededelingenMatcher.group( 3 ).trim( ) + "; " + mutatieMededelingenMatcher.group( 2 ).trim( );
			logger.fine( "match 3, naam: " + mutatieMededelingenMatcher.group( 1 ).trim( ) + " omschrijving, kenmerk: " + mutatieMededelingenStrippedString );
			return;
		}

		// Geen Naam of omschrijving: betaling met kaart
		mutatieMededelingenPattern = Pattern.compile( "(.*?)(?:Valutadatum:.*?)" );
		mutatieMededelingenMatcher = mutatieMededelingenPattern.matcher( mutatieMededelingenString );
		logger.finer( "mutatieMededelingenMatcher: " + mutatieMededelingenMatcher + ", count:" + mutatieMededelingenMatcher.groupCount( ) );
		if ( mutatieMededelingenMatcher.matches( ) ) {
			// Gebruik alles voor de valutadatum op
			mutatieMededelingenStrippedString = mutatieMededelingenMatcher.group( 1 ).trim( );
			logger.fine( "match 4: " + mutatieMededelingenStrippedString );
			return;
		}

		// Geen match: gebruik de gehele mededelingen
		mutatieMededelingenStrippedString = mutatieMededelingenString.trim( );
		logger.fine( "geen match: " + mutatieMededelingenStrippedString );
	}

	public String getMutatieMededelingenStrippedString( ) {
		return mutatieMededelingenStrippedString;
	}
}
