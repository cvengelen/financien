package financien.waardedatum;

import javax.swing.*;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.logging.Logger;

/**
 * Class to calculate the return on investment for an investment fund account,
 * both from the start date of the account, and from a chosen start date.
 * @author Chris van Engelen
 */

public class Rendement {
    final private Logger logger = Logger.getLogger( Rendement.class.getCanonicalName() );

    final Connection connection;
    final String waardeDatumString;
    final long waardeDatumTimeInMillis;
    final String rendementVanafDatumString;
    final Date rendementVanafDate;
    final long rendementVanafTimeInMillis;

    double mutatieAandelenSom;
    double winstAandelen;
    double rendementPerJaar;
    double rendementTotaal;
    double aantalJaren;
    double rendementVanaf;

    private static final long milliSecondsPerDay = 24 * 60 * 60 * 1000;

    public Rendement( final Connection connection,
                      final String waardeDatumString, final long waardeDatumTimeInMillis,
                      final String rendementVanafDatumString, final long rendementVanafTimeInMillis,
                      final Date rendementVanafDate ) {
        this.connection = connection;
        this.waardeDatumString = waardeDatumString;
        this.waardeDatumTimeInMillis = waardeDatumTimeInMillis;
        this.rendementVanafDatumString = rendementVanafDatumString;
        this.rendementVanafTimeInMillis = rendementVanafTimeInMillis;
        this.rendementVanafDate = rendementVanafDate;
    }

    // Rendement berekening
    boolean calculateRendement( final int rekeningId,
                                final String rekeningString,
                                final double waarde,
                                final String startDatumString ) {
        try {
            Statement mutatieAandelenStatement = connection.createStatement( );
            ResultSet mutatieAandelenResultSet =
                    mutatieAandelenStatement.executeQuery( "SELECT mutatie_aandelen, datum" +
                            " FROM rekening_mutatie " +
                            " LEFT JOIN rubriek ON rekening_mutatie.rubriek_id = rubriek.rubriek_id " +
                            " WHERE rekening_id = " + rekeningId +
                            " AND rubriek.groep_id = 1000 " +
                            " AND datum >= '" + startDatumString + "'" +
                            " AND datum <= '" + waardeDatumString + "'" +
                            " AND NOT mutatie_aandelen IS NULL" +
                            " ORDER BY datum" );

            logger.fine( "rendement aandelen voor " + rekeningString );

            // 20160101: nieuwe berekening
            // De waarde is de som over de mutaties,
            //    plus voor elke mutatie het bedrag van de mutatie maal het rendement per dag,
            //    maal het aantal dagen tot de waarde datum.
            // In formule:
            //   waarde = som(mutatie(i)) + som(rendementPerDag * mutatie(i) * dagenTotWaardeDatumDate(i))
            // Het rendement per dag kan uit de som gehaald worden:
            //   waarde = som(mutatie(i)) + rendementPerDag * som(mutatie(i) * dagenTotWaardeDatumDate(i))
            // En dus kan het rendement per dag bepaald worden met:
            //   rendementPerDag = (waarde - som(mutatie(i)) / som(mutatie(i) * dagenTotWaardeDatumDate(i))

            double somMutatieMaalDagenTotWaardeDatum = 0;
            long dagTotaal = 0;
            mutatieAandelenSom = 0;

            // 20160101: test rendement vanaf compare datum 2015-01-01
            // 20261204: Rendement vanaf gekozen datum
            final Statement waardeVanafDatumStatement = connection.createStatement( );
            final String waardeVanafDatumQueryString = "SELECT waarde FROM waarde " +
                    " WHERE rekening_id = " + rekeningId + " AND datum = '" + rendementVanafDatumString + "'";
            final ResultSet waardeVanafDatumResultSet = waardeVanafDatumStatement.executeQuery( waardeVanafDatumQueryString );

            double waardeOpVanafDatum = 0;
            if ( waardeVanafDatumResultSet.next( ) ) waardeOpVanafDatum = waardeVanafDatumResultSet.getDouble( 1 );

            // Get the difference in days from the "rendement vanaf" date, to the "waarde" date
            long waardeVanafDiffTimeInDays = ( waardeDatumTimeInMillis - rendementVanafTimeInMillis ) / milliSecondsPerDay;

            // Som over de waarde op de vanaf datum en de mutaties (in/uit) tussen de vanaf datum en de waarde datum
            double waardeVanafMutatieAandelenSom = waardeOpVanafDatum;

            // Som over de waarde op de vanaf datum of de mutatie,
            //   maal het aantal dagen dat de waarde op de vanaf datum of de mutatie rendement heeft gegeven
            double waardeVanafMutatieAandelenMaalDagenTotWaardeDatumSom = waardeOpVanafDatum * waardeVanafDiffTimeInDays;
            logger.fine( "Rendement vanaf datum: " + rendementVanafDatumString +
                    ", delta dagen: " + waardeVanafDiffTimeInDays + ", vanaf waarde: " + waardeOpVanafDatum );

            // Loop over alle mutaties in het fonds op of na de startdatum
            boolean first = true;
            while ( mutatieAandelenResultSet.next( ) ) {
                final double mutatieAandelen = mutatieAandelenResultSet.getDouble( 1 );
                final Date mutatieAandelenDate = mutatieAandelenResultSet.getDate( 2 );

                // Som over de mutaties
                mutatieAandelenSom += mutatieAandelen;

                // 20160101: nieuwe berekening
                // Bepaal aantal dagen van mutatie datum tot de waarde datum
                GregorianCalendar gregorianCalendar = new GregorianCalendar();
                gregorianCalendar.setTime( mutatieAandelenDate );
                long mutatieAandelenTimeInMillis = gregorianCalendar.getTimeInMillis( );
                long mutatieAandelenDiffTimeInDays = ( waardeDatumTimeInMillis - mutatieAandelenTimeInMillis ) / milliSecondsPerDay;

                // Test of dit de eerste mutatie is op of na de startdatum
                if ( first ) {
                    // Het aantal dagen vanaf de eerste mutatie tot de waarde datum
                    dagTotaal = mutatieAandelenDiffTimeInDays;

                    // Controleer of de waarde op de vanaf datum 0 was: dus voor de startdatum van het fonds,
                    if (waardeOpVanafDatum == 0) {
                        // Zet de vanaf datum ook op de datum van de eerste mutatie
                        waardeVanafDiffTimeInDays = mutatieAandelenDiffTimeInDays;
                        logger.fine("waarde op vanaf datum: " + waardeOpVanafDatum +
                                ", vanaf datum gezet op datum eerste mutatie: " + waardeVanafDiffTimeInDays);
                    }

                    first = false;
                }

                // Som over de mutatie maal het aantal dagen dat de mutatie rendement heeft gegeven
                somMutatieMaalDagenTotWaardeDatum += mutatieAandelen * mutatieAandelenDiffTimeInDays;
                logger.finer( "Mutatie datum: " + mutatieAandelenDate +
                        ", delta dagen: " + mutatieAandelenDiffTimeInDays +
                        ", mutatie: " + mutatieAandelen +
                        ", som(mutatie(i) * dagenTotWaardeDatumDate(i)): " + somMutatieMaalDagenTotWaardeDatum );

                // Controleer of de mutatie na de vanaf datum ligt
                if ( mutatieAandelenDate.after( rendementVanafDate ) ) {
                    // Som over de waarde op de vanaf datum en alle mutaties (in en uit) na de vanaf datum
                    waardeVanafMutatieAandelenSom += mutatieAandelen;
                    waardeVanafMutatieAandelenMaalDagenTotWaardeDatumSom += mutatieAandelen * mutatieAandelenDiffTimeInDays;
                    logger.finer("datum mutatie (in/uit): " + mutatieAandelenDate + ", som waarde en mutaties: " + waardeVanafMutatieAandelenSom);
                }
            }

            // 20160101: Nieuwe berekening
            winstAandelen = waarde - mutatieAandelenSom;
            double rendementPerDag = winstAandelen / somMutatieMaalDagenTotWaardeDatum;
            rendementPerJaar = rendementPerDag * 365D;
            rendementTotaal = rendementPerDag * dagTotaal;
            aantalJaren = 1D * dagTotaal / 365D;
            logger.fine( String.format( "Waarde nu: %s, aantal jaren: %.2f, rendementPerJaar: %.4f, rendementTotaal: %.4f", waarde, aantalJaren, rendementPerJaar, rendementTotaal ) );

            // 20160101: rendement tussen de vanaf datum en de datum van de waarde
            double rendementVanafPerDag = ( waarde - waardeVanafMutatieAandelenSom ) / waardeVanafMutatieAandelenMaalDagenTotWaardeDatumSom;
            rendementVanaf = rendementVanafPerDag * waardeVanafDiffTimeInDays;
            double rendementVanafDatumTotWaardeDatum = rendementVanafPerDag * waardeVanafDiffTimeInDays;
            double aantalJarenVanafDatumTotWaardeDatum = 1D * waardeVanafDiffTimeInDays / 365D;
            logger.fine( String.format( "Waarde nu: %s, aantal rendement vanaf jaren: %.2f, rendementVanaf: %.4f, rendementVanafDatumTotWaardeDatum: %.4f", waarde, aantalJarenVanafDatumTotWaardeDatum, rendementVanaf, rendementVanafDatumTotWaardeDatum ) );
        } catch ( SQLException sqlException ) {
            logger.severe( "SQLException in mutatieAandelenStatement: " + sqlException.getMessage( ) );
            return false;
        }

        return true;
    }

    double getMutatieAandelenSom( ) { return mutatieAandelenSom; }
    double getWinstAandelen( ) { return winstAandelen; }
    double getRendementPerJaar( ) { return rendementPerJaar; }
    double getRendementTotaal( ) { return rendementTotaal; }
    double getAantalJaren( ) { return aantalJaren; }
    double getRendementVanaf( ) { return rendementVanaf; }
}
