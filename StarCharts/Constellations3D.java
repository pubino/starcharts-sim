// cd ..; java StarCharts.Constellations3D; cd -
package StarCharts;

import java.awt.*;
import java.awt.print.*;
import java.awt.event.*;
import java.awt.Graphics.*;
import java.awt.image.*;
import java.util.*;
import java.io.*;
import java.text.*;
import java.util.Hashtable;
import javax.swing.*;

import myutil.*;
import myutil.Format;

public class Constellations3D extends Panel implements ActionListener, SimApp
{
	static StarData star[] = new StarData[10000];
	static LineData ralines[] = new LineData[12];
	static LineData declines[] = new LineData[11];
	static LineData eclipticlines[] = new LineData[4];
	static ConstlData constl[] = new ConstlData[867];
	static ConstlBdy cby[] = new ConstlBdy[6668];
	static CnameData cname[] = new CnameData[89];
	static OnameData nebname[] = new OnameData[110];
	static PgonData milkyway[][] = new PgonData[5][44365];
	static String cname3[] = new String[89];
	static int starSort[] = new int[10000];

	static int n_constl;
	static int n_cby;
	static int[] n_mw = new int[5];

	static int Gal = 1;
	static int PN  = 2;
	static int GC  = 3;
	static int Neb = 4;
	static int SNR = 5;
	static int OC  = 6;
	static int Oth = 7;

	static double infinity = 1000000.0;

	double parallax_factor = 0.1;
	static double sun_dist = 15;

	static double ra0, dec0;

	JTextField PARALLAX;
	JTextField SUNDIST;
        Button READ;
        Button SHOW;
        Button PREV;
        Button NEXT;
	Button PRINT;
	GridPanel gp, gp2;
	Panel bp;
	JComboBox SELECTION;
	JComboBox SHOWHIDENEB;
	JComboBox SHOWHIDELINES;
	Constellations3DCanvas ccl, ccr;
	int chart=1;

        public static void main(String[] args) {
                new AppletFrame(new Constellations3D(), 1140, 650);
        }

	public void init()
	{
	    int i,j;
	    double x,y,z;
	    double ra, dec;

	    for (j=0; j<4; j++) {
	        eclipticlines[j] = new LineData();
		int len = 2;
		eclipticlines[j].len = len;
		eclipticlines[j].RA = new double[len];
		eclipticlines[j].DE = new double[len];
		eclipticlines[j].x = new double[len];
		eclipticlines[j].y = new double[len];
		eclipticlines[j].z = new double[len];
	    }
	    double edec = 17+2.0/60+37.7/3600;
	    eclipticlines[0].RA[0] =  3; eclipticlines[0].DE[0] =  edec;
	    eclipticlines[0].RA[1] =  9; eclipticlines[0].DE[1] =  edec;
	    eclipticlines[1].RA[0] =  9; eclipticlines[1].DE[0] =  edec;
	    eclipticlines[1].RA[1] = 15; eclipticlines[1].DE[1] = -edec;
	    eclipticlines[2].RA[0] = 15; eclipticlines[2].DE[0] = -edec;
	    eclipticlines[2].RA[1] = 21; eclipticlines[2].DE[1] = -edec;
	    eclipticlines[3].RA[0] = 21; eclipticlines[3].DE[0] = -edec;
	    eclipticlines[3].RA[1] =  3; eclipticlines[3].DE[1] =  edec;

	    for (j=0; j<12; j++) {
	        ralines[j] = new LineData();
		int len = 500;
		ralines[j].len = len;
		ralines[j].RA = new double[len];
		ralines[j].DE = new double[len];
		ralines[j].x = new double[len];
		ralines[j].y = new double[len];
		ralines[j].z = new double[len];
		for (i=0; i<len; i++) {
		    ra = ralines[j].RA[i] = 2*j;
		    dec = ralines[j].DE[i] = -75 + (150.0*i)/(len-1);
		}
	    }

	    for (j=0; j<11; j++) {
	        declines[j] = new LineData();
		int len = 500;
		declines[j].len = len;
		declines[j].RA = new double[len];
		declines[j].DE = new double[len];
		declines[j].x = new double[len];
		declines[j].y = new double[len];
		declines[j].z = new double[len];
		for (i=0; i<len; i++) {
		    ra = declines[j].RA[i] = (24.0*i)/(len-1);
		    dec = declines[j].DE[i] = -75 + 15*j;
		}
	    }
	    setFont(new Font("Courier", Font.BOLD, 12));
	    setBackground(Color.white);
	    readData();

	    READ  = new Button("Read");
	    SHOW  = new Button("Show Chart");
	    PREV  = new Button("Previous Chart");
	    NEXT  = new Button("Next Chart");
	    PRINT = new Button("Print");
	    PARALLAX = new JTextField(6); PARALLAX.setText(""+parallax_factor);
	    SUNDIST = new JTextField(6); SUNDIST.setText(""+sun_dist);
	    SELECTION = new JComboBox();
	    for (j=0; j<89; j++) {
		SELECTION.addItem(cname[j].name);
	    }
	    SHOWHIDENEB = new JComboBox();
	    SHOWHIDENEB.addItem("Show Nebulae");
	    SHOWHIDENEB.addItem("Hide Nebulae");
	    SHOWHIDELINES = new JComboBox();
	    SHOWHIDELINES.addItem("Show Lines");
	    SHOWHIDELINES.addItem("Hide Lines");

	    READ.addActionListener( this );
	    SHOW.addActionListener( this );
	    PREV.addActionListener( this );
	    NEXT.addActionListener( this );
	    PRINT.addActionListener( this );
	    PARALLAX.addActionListener( this );
	    SUNDIST.addActionListener( this );
	    SELECTION.addActionListener( this );
	    SHOWHIDENEB.addActionListener( this );
	    SHOWHIDELINES.addActionListener( this );

	    PARALLAX.setToolTipText("Factor to multiply parallax by for 3D.  Use +/-0.1 for 3D.");
	    SUNDIST.setToolTipText("Distance from Sun in parsecs.");

	    gp = new GridPanel();
	    gp2 = new GridPanel();
	    ccl = new Constellations3DCanvas(star,starSort,ralines,declines,
		    	eclipticlines, constl,cname,cname3,cby,nebname,milkyway);
	    ccr = new Constellations3DCanvas(star,starSort,ralines,declines,
		    	eclipticlines, constl,cname,cname3,cby,nebname,milkyway);

	    gp.add(SELECTION, 1,1);
	    gp.add(SHOW, 2,1);
	    gp.add(PREV, 3,1);
	    gp.add(NEXT, 4,1);
	    // gp.add(PRINT, 3,1);
	    gp.add(new JLabel("  parallax factor="), 5,1);
	    gp.add(PARALLAX, 6,1);
	    gp.add(new JLabel("  Sun distance="), 7,1);
	    gp.add(SUNDIST, 8,1);
	    gp.add(SHOWHIDENEB, 9,1);
	    gp.add(SHOWHIDELINES, 10,1);

	    gp2.add(ccl);
	    gp2.add(new JLabel("  "));
	    gp2.add(ccr);

	    add(gp);
	    add(gp2);

	    ccl.setSize(560,560);
	    ccr.setSize(560,560);
	}

	public void start() {
		// No-op for this simulation
	}

	public void itemStateChanged(ItemEvent e) {
	}

        public void actionPerformed(ActionEvent e)
        {
	        boolean showneb = false, showlines = false;
	        parallax_factor = SL.atof(PARALLAX.getText());
	        sun_dist = SL.atof(SUNDIST.getText());
		if (SHOWHIDENEB.getSelectedItem().equals("Show Nebulae")) {
		    showneb = true;
		}
		if (SHOWHIDELINES.getSelectedItem().equals("Show Lines")) {
		    showlines = true;
		}
		if (e.getSource() == SHOW) {
		    int j;
		    for (j=0; j<89; j++) {
			if (SELECTION.getSelectedItem().equals(cname[j].name)) {
			    ccl.chart = j;
			    ccr.chart = j;
			    break;
			}
		    }
		    /*
		    cc.chart++;
		    if (cc.chart >= 89) cc.chart = 0;
		    */
		    gnomonic(ccl.chart);
		    ccl.setn(n_constl,n_cby,n_mw,showneb,showlines);
		    ccl.setp(-parallax_factor);
		    ccl.run();
		    gnomonic(ccr.chart);
		    ccr.setn(n_constl,n_cby,n_mw,showneb,showlines);
		    ccr.setp(parallax_factor);
		    ccr.run();
		    System.out.println("chart = "+ccl.chart);
                } else
		if (e.getSource() == PREV) {
		    ccl.chart--;
		    if (ccl.chart < 0) ccl.chart = 88;
		    ccr.chart = ccl.chart;
		    SELECTION.setSelectedItem(cname[ccl.chart].name);
		    gnomonic(ccl.chart);
		    ccl.setn(n_constl,n_cby,n_mw,showneb,showlines);
		    ccl.setp(-parallax_factor);
		    ccl.run();
		    gnomonic(ccr.chart);
		    ccr.setn(n_constl,n_cby,n_mw,showneb,showlines);
		    ccr.setp(parallax_factor);
		    ccr.run();
		    System.out.println("chart = "+ccl.chart);
                } else
		if (e.getSource() == NEXT) {
		    ccl.chart++;
		    if (ccl.chart >= 89) ccl.chart = 0;
		    ccr.chart = ccl.chart;
		    SELECTION.setSelectedItem(cname[ccl.chart].name);
		    gnomonic(ccl.chart);
		    ccl.setn(n_constl,n_cby,n_mw,showneb,showlines);
		    ccl.setp(-parallax_factor);
		    ccl.run();
		    gnomonic(ccr.chart);
		    ccr.setn(n_constl,n_cby,n_mw,showneb,showlines);
		    ccr.setp(parallax_factor);
		    ccr.run();
		    System.out.println("chart = "+ccl.chart);
                } else
		if (e.getSource() == PRINT) {
		    ccl.close();
		    ccr.close();
		}
        }

	// Helper method to get BufferedReader from classpath resource
	static BufferedReader getResourceReader(String resourceName) throws IOException {
	    InputStream is = Constellations3D.class.getResourceAsStream("/StarCharts/data/" + resourceName);
	    if (is == null) {
	        throw new IOException("Resource not found: " + resourceName);
	    }
	    return new BufferedReader(new InputStreamReader(is));
	}

	static void readData()
	{
	    RectCoord coord;
	    String starfile="catalog";
	    String notesfile="notes";
	    String constlfile="DefaultConstL.cln"; n_constl = 647;
	    String cnamefile="CONSTLABEL.CLA";
	    String cbyfile="constb.cby"; n_cby = 6668;
	    String nebnamefile="NebulaNames.txt";
	    String[] mwfile = new String[5];
	    mwfile[0]="mw_sh1.dat"; n_mw[0] = 44365;
	    mwfile[1]="mw_sh2.dat"; n_mw[1] =  9860;
	    mwfile[2]="mw_sh3.dat"; n_mw[2] =  3610;
	    mwfile[3]="mw_sh4.dat"; n_mw[3] =   943;
	    mwfile[4]="mw_sh5.dat"; n_mw[4] =   247;

	    String line=null;
	    String name;
	    int i, j, k, n;
	    double x,y,z;
	    BufferedReader in;
	    Object val;

	    double ra, dec;

	    for (j=0; j<5; j++) {
	      try { in = getResourceReader(mwfile[j]); }
	      catch (IOException fe)
	      { System.err.println("milkyway file not found: " + mwfile[j]); return; }

	      for (k=0; ; k++) {
		try { line = in.readLine(); }
		catch (IOException e) {System.err.println("IO Error");}

	        if (line == null) break;

		milkyway[j][k] = new PgonData();
		milkyway[j][k].RAh = SL.atoi(line.substring(0,2).trim());
		milkyway[j][k].RAm = SL.atoi(line.substring(2,4).trim());
		milkyway[j][k].RAs = SL.atof(line.substring(4,6).trim());
		milkyway[j][k].DEsign = line.substring(6,7);
		milkyway[j][k].DEd = SL.atoi(line.substring(7,9).trim());
		milkyway[j][k].DEm = SL.atoi(line.substring(9,11).trim());
		milkyway[j][k].DEs = SL.atof(line.substring(11,13).trim());
		ra  = milkyway[j][k].RAh + milkyway[j][k].RAm/60.0
		                      + milkyway[j][k].RAs/3600.0;
		milkyway[j][k].RA = ra;
		dec = milkyway[j][k].DEd + milkyway[j][k].DEm/60.0
		                      + milkyway[j][k].DEs/3600.0;
		if (milkyway[j][k].DEsign.equals("-")) dec *= -1;
		milkyway[j][k].DE = dec;

		coord = getCoord(ra,dec,infinity);
		milkyway[j][k].x = coord.x;
		milkyway[j][k].y = coord.y;
		milkyway[j][k].z = coord.z;
	      }
	    }

	    try { in = getResourceReader(starfile); }
	    catch (IOException fe)
	    { System.err.println("catalog file not found"); return; }

	    int BSnum;

	    for (k=0; ; k++) {
		String ps;
		try { line = in.readLine(); }
		catch (IOException e) {System.err.println("IO Error");}

	        if (line == null) break;

		BSnum = SL.atoi(line.substring(0,4).trim());
		star[BSnum] = new StarData();
		star[BSnum].RAh = SL.atoi(line.substring(75,77).trim());
		star[BSnum].RAm = SL.atoi(line.substring(77,79).trim());
		star[BSnum].RAs = SL.atof(line.substring(79,83).trim());
		star[BSnum].DEsign = line.substring(83,84);
		star[BSnum].DEd = SL.atoi(line.substring(84,86).trim());
		star[BSnum].DEm = SL.atoi(line.substring(86,88).trim());
		star[BSnum].DEs = SL.atof(line.substring(88,90).trim());
		star[BSnum].mag = SL.atof(line.substring(102,107).trim());
		star[BSnum].constl = line.substring(11,14).trim().toUpperCase();
		ps = line.substring(162,166).trim();
		if (ps.matches("")) { star[BSnum].parallax = 0.00001; }
		else { star[BSnum].parallax = SL.atof(ps); }
		star[BSnum].SpectralClass = line.substring(129,130).trim();
		if (star[BSnum].SpectralClass.matches("N") ||
		    // star[BSnum].SpectralClass.matches("W") ||
		    // star[BSnum].SpectralClass.matches("S") ||
		    // star[BSnum].SpectralClass.matches("C") ||
		    star[BSnum].SpectralClass.matches("p")) {
		    System.out.println(line);
		}

		ra  = star[BSnum].RAh + star[BSnum].RAm/60.0
		                      + star[BSnum].RAs/3600.0;
		star[BSnum].RA = ra;

		dec = star[BSnum].DEd + star[BSnum].DEm/60.0
		                      + star[BSnum].DEs/3600.0;
		if (star[BSnum].DEsign.equals("-")) dec *= -1;
		star[BSnum].DE = dec;

		star[BSnum].dist = 1.0/star[BSnum].parallax;
		star[BSnum].origmag = star[BSnum].mag;
		star[BSnum].absmag
		    = star[BSnum].mag - 5*(Math.log10(star[BSnum].dist)-1);

		coord = getCoord(ra,dec,star[BSnum].dist);
		star[BSnum].x = coord.x;
		star[BSnum].y = coord.y;
		star[BSnum].z = coord.z;
		star[BSnum].parallax = coord.p;
	    }
	    star[0] = new StarData();
	    star[0].RAh = 0;
	    star[0].RAm = 0;
	    star[0].RAs = 0;
	    star[0].DEsign = " ";
	    star[0].DEd = 0;
	    star[0].DEm = 0;
	    star[0].DEs = 0;
	    star[0].mag = -26.7;
	    star[0].constl = "";
	    star[0].parallax = 1/4.85e-6;
	    star[0].SpectralClass = "G";
	    ra  = star[0].RAh + star[0].RAm/60.0 + star[0].RAs/3600.0;
	    star[0].RA = ra;
	    dec = star[0].DEd + star[0].DEm/60.0 + star[0].DEs/3600.0;
	    if (star[0].DEsign.equals("-")) dec *= -1;
	    star[0].DE = dec;
	    star[0].dist = 1/star[0].parallax;
	    star[0].absmag
		    = star[0].mag - 5*(Math.log10(star[0].dist)-1);

	    coord = getCoord(ra,dec,star[0].dist);
	    star[0].x = coord.x;
	    star[0].y = coord.y;
	    star[0].z = coord.z;
	    star[0].parallax = coord.p;

	    for (k=0; k<10000; k++) {
		starSort[k] = k;
	    }
	    // qksort(starSort,0,9999);

	    try { in = getResourceReader(notesfile); }
	    catch (IOException fe)
	    { System.err.println("notes file not found"); return; }

	    for (k=0; ; k++) {
		try { line = in.readLine(); }
		catch (IOException e) {System.err.println("IO Error");}

	        if (line == null) break;

		String type = line.substring(6,9);
		BSnum = SL.atoi(line.substring(1,5).trim());
		if (type.equals("1N:") && star[BSnum] != null) {
		    int idx = line.indexOf(';');
		    if (idx == -1) idx = line.length();
		    star[BSnum].name = line.substring(12,idx);
		}
	    }
	    star[7417].name = "ALBERIO";
	    star[0].name = "SUN";

	    try { in = getResourceReader(constlfile); }
	    catch (IOException fe)
	    { System.err.println("constellation file not found"); return; }

	    for (k=0; k<n_constl; k++) {  // DefaultConstL=647, ReyConstL=867
		double ra1, ra2, de1, de2;

		try { line = in.readLine(); }
		catch (IOException e) {System.err.println("IO Error");}

	        if (line == null) break;

		constl[k] = new ConstlData();
		ra1 = constl[k].RA1 = SL.atof(line.substring(0,8).trim());
		de1 = constl[k].DE1 = SL.atof(line.substring(9,17).trim());
		ra2 = constl[k].RA2 = SL.atof(line.substring(18,26).trim());
		de2 = constl[k].DE2 = SL.atof(line.substring(27,35).trim());

		coord = getCoord(ra1,de1,infinity);
		constl[k].x1 = coord.x;
		constl[k].y1 = coord.y;
		constl[k].z1 = coord.z;

		coord = getCoord(ra2,de2,infinity);
		constl[k].x2 = coord.x;
		constl[k].y2 = coord.y;
		constl[k].z2 = coord.z;
	    }

	    try { in = getResourceReader(cbyfile); }
	    catch (IOException fe)
	    { System.err.println("constellation boundary file not found"); return; }

	    int kk = 0;
	    for (k=0; k<n_cby; k++) {
		double ra1, de1;
		String name3;

		try { line = in.readLine(); }
		catch (IOException e) {System.err.println("IO Error");}

	        if (line == null) break;

		cby[k] = new ConstlBdy();
		ra1 = cby[k].RA = SL.atof(line.substring(0,10).trim());
		de1 = cby[k].DE = SL.atof(line.substring(11,22).trim());
		name3 = cby[k].NAME3 = line.substring(23,27).trim();

		coord = getCoord(ra1,de1,infinity);
		cby[k].x = coord.x;
		cby[k].y = coord.y;
		cby[k].z = coord.z;

		if (k==0) {
		    cname3[kk] = name3; kk++;
		} else {
		    if (!name3.equals(cname3[kk-1])) {
			cname3[kk] = name3; kk++;
		    }
		}
	    }

	    try { in = getResourceReader(cnamefile); }
	    catch (IOException fe)
	    { System.err.println("constellation name file not found"); return; }

	    for (k=0; k<89; k++) {
		try { line = in.readLine(); }
		catch (IOException e) {System.err.println("IO Error");}

	        if (line == null) break;

		cname[k] = new CnameData();
		ra = cname[k].RA = SL.atof(line.substring(0,6).trim());
		dec = cname[k].DE = SL.atof(line.substring(9,16).trim());
		cname[k].name = line.substring(25,line.length()).trim();
		cname[k].name3 = line.substring(19,23).trim().toUpperCase();

		coord = getCoord(ra,dec,infinity);
		cname[k].x = coord.x;
		cname[k].y = coord.y;
		cname[k].z = coord.z;
	    }

	    try { in = getResourceReader(nebnamefile); }
	    catch (IOException fe)
	    { System.err.println("nebula name file not found"); return; }

	    for (k=0; k<110; k++) {
		String type, hpos;
		try { line = in.readLine(); }
		catch (IOException e) {System.err.println("IO Error");}

	        if (line == null) break;

		nebname[k] = new OnameData();
		ra = nebname[k].RA = SL.atof(line.substring(0,11).trim());
		dec = nebname[k].DE = SL.atof(line.substring(14,26).trim());
		type = line.substring(29,32);
		hpos = line.substring(35,36);
		nebname[k].name = line.substring(38,line.length()).trim();

		coord = getCoord(ra,dec,infinity);
		nebname[k].x = coord.x;
		nebname[k].y = coord.y;
		nebname[k].z = coord.z;

		if (hpos.equals("L")) {nebname[k].hpos = "LEFT";} else
		if (hpos.equals("R")) {nebname[k].hpos = "RIGHT";} else
		                      {nebname[k].hpos = "CENTER";}

		if (type.equals("Gal")) {nebname[k].type = Gal;} else
		if (type.equals("PN ")) {nebname[k].type = PN ;} else
		if (type.equals("GC ")) {nebname[k].type = GC ;} else
		if (type.equals("Neb")) {nebname[k].type = Neb;} else
		if (type.equals("SNR")) {nebname[k].type = SNR;} else
		if (type.equals("OC ")) {nebname[k].type = OC ;} else
		                        {nebname[k].type = Oth;}
	    }
	}

	static void gnomonic(int chart)
	{
	    int i, j, k, n;
	    double xbar, ybar, zbar;
	    double r, rho, theta, phi;
	    double ra, dec;

	    /****************************************************
	     * Compute ra and dec (in radians) of barycenter.
	     ***************************************************/

	    ra0  = 2*Math.PI*cname[chart].RA/24;
	    dec0 = 2*Math.PI*cname[chart].DE/360;

	    /****************************************************
	     * Finally, compute coords
	     ***************************************************/

	    for (j=0; j<4; j++) {
		for (i=0; i<2; i++) {
		    ra = eclipticlines[j].RA[i];
		    dec = eclipticlines[j].DE[i];
		    RectCoord coord = getCoord(ra,dec,infinity);
		    eclipticlines[j].x[i] = coord.x;
		    eclipticlines[j].y[i] = coord.y;
		    eclipticlines[j].z[i] = coord.z;
		}
	    }

	    for (j=0; j<12; j++) {
		int len = 500;
		for (i=0; i<len; i++) {
		    ra = ralines[j].RA[i];
		    dec = ralines[j].DE[i];

		    RectCoord coord = getCoord(ra,dec,infinity);
		    ralines[j].x[i] = coord.x;
		    ralines[j].y[i] = coord.y;
		    ralines[j].z[i] = coord.z;
		}
	    }

	    for (j=0; j<11; j++) {
		int len = 500;
		for (i=0; i<len; i++) {
		    ra = declines[j].RA[i];
		    dec = declines[j].DE[i];

		    RectCoord coord = getCoord(ra,dec,infinity);
		    declines[j].x[i] = coord.x;
		    declines[j].y[i] = coord.y;
		    declines[j].z[i] = coord.z;
		}
	    }
	    for (j=0; j<5; j++) {
	      for (k=0; k<44365 && milkyway[j][k]!=null; k++) {
		ra  = milkyway[j][k].RAh + milkyway[j][k].RAm/60.0
		                      + milkyway[j][k].RAs/3600.0;
		dec = milkyway[j][k].DEd + milkyway[j][k].DEm/60.0
		                      + milkyway[j][k].DEs/3600.0;
		if (milkyway[j][k].DEsign.equals("-")) dec *= -1;

		RectCoord coord = getCoord(ra,dec,infinity);
		milkyway[j][k].x = coord.x;
		milkyway[j][k].y = coord.y;
		milkyway[j][k].z = coord.z;
	      }
	    }

	    for (k=0; k<10000; k++) {
		if (star[k]!=null) {
		    ra  = star[k].RAh + star[k].RAm/60.0 + star[k].RAs/3600.0;
		    dec = star[k].DEd + star[k].DEm/60.0 + star[k].DEs/3600.0;
		    if (star[k].DEsign.equals("-")) dec *= -1;

		    RectCoord coord = getCoord(ra,dec,star[k].dist);
		    star[k].x = coord.x;
		    star[k].y = coord.y;
		    star[k].z = coord.z;
		    star[k].parallax = coord.p;
		}
	    }

	    for (k=0; k<n_constl; k++) {  // DefaultConstL=647, ReyConstL=867
		double ra1, ra2, de1, de2;

		ra1 = constl[k].RA1;
		de1 = constl[k].DE1;
		ra2 = constl[k].RA2;
		de2 = constl[k].DE2;

		RectCoord coord = getCoord(ra1,de1,infinity);
		constl[k].x1 = coord.x;
		constl[k].y1 = coord.y;
		constl[k].z1 = coord.z;

		coord = getCoord(ra2,de2,infinity);
		constl[k].x2 = coord.x;
		constl[k].y2 = coord.y;
		constl[k].z2 = coord.z;
	    }

	    for (k=0; k<n_cby; k++) {
		double ra1, de1;

		ra1 = cby[k].RA;
		de1 = cby[k].DE;

		RectCoord coord = getCoord(ra1,de1,infinity);
		cby[k].x = coord.x;
		cby[k].y = coord.y;
		cby[k].z = coord.z;
	    }

	    for (k=0; k<89; k++) {
		ra = cname[k].RA;
		dec = cname[k].DE;

		RectCoord coord = getCoord(ra,dec,infinity);
		cname[k].x = coord.x;
		cname[k].y = coord.y;
		cname[k].z = coord.z;
	    }

	    for (k=0; k<110 && nebname[k]!=null; k++) {
		ra = nebname[k].RA;
		dec = nebname[k].DE;

		RectCoord coord = getCoord(ra,dec,infinity);
		nebname[k].x = coord.x;
		nebname[k].y = coord.y;
		nebname[k].z = coord.z;
	    }
	}

	static RectCoord getCoord(double ra, double de, double rho)
	{
		/****************************************************
		 * We use the gnomonic projection.
		 ***************************************************/

	        double parallax;
		double phi   = 2*Math.PI*(90-de)/360;
		double theta = 2*Math.PI*ra/24;

		double x = rho*Math.sin(phi)*Math.cos(theta);
		double y = rho*Math.sin(phi)*Math.sin(theta);
		double z = rho*Math.cos(phi);
		double x1, y1, z1, x2, y2, z2, x3, y3, z3, zabs;

		x1 =  Math.cos(ra0)*x + Math.sin(ra0)*y;
		y1 = -Math.sin(ra0)*x + Math.cos(ra0)*y;
		z1 =  z;

		x2 =  Math.cos(dec0)*x1 + Math.sin(dec0)*z1;
		y2 =  y1;
		z2 = -Math.sin(dec0)*x1 + Math.cos(dec0)*z1;

		x3 = y2;
		y3 = z2;
		z3 = x2;

		z3 += sun_dist;
		parallax = 1/Math.sqrt(x3*x3 + y3*y3 + z3*z3);

		zabs = Math.abs(z3);

		x3 /= zabs; y3 /= zabs; z3 /= zabs;
		x3 *= -1;

		RectCoord coord = new RectCoord();

		coord.x = x3;
		coord.y = y3;
		coord.z = z3;
		coord.p = parallax;

		return coord;
	}

	public static void qksort(int[] v, int left, int right)
	{
	    int i, last;

	    if (left >= right) return;  /* do nothing if array contains
                                        fewer than two elements */

	    swap(v, left, (left + right)/2);	/* move partition elem */
	    last = left;				/* to v[left] */
	    for (i = left+1; i <= right; i++) {	/* partition */
	      if (star[v[i]] != null && star[v[left]] != null) {
		if (star[v[i]].mag > star[v[left]].mag) {
		    swap(v, ++last, i);
		}
	      }
	    }
	    swap(v, left, last);	/* restore partition elem */
	    qksort(v, left, last-1);
	    qksort(v, last+1, right);
	}

	/*  *** swap: interchange v[i] and v[j] */

	static void swap(int[] v, int i, int j)
	{
	    int temp;
	    temp = v[i]; v[i] = v[j]; v[j] = temp;
	}
}

class RectCoord
{
    double x; double y; double z; double p;
}

class StarData
{
    String name;
    int RAh;
    int RAm;
    double RAs;
    String DEsign;
    int DEd;
    int DEm;
    double DEs;
    double RA;
    double DE;
    double x;
    double y;
    double z;
    double mag;
    double origmag;
    double absmag;
    double parallax;
    double dist; // parsecs
    String SpectralClass;
    String constl;
}

class PgonData
{
    int RAh;
    int RAm;
    double RAs;
    String DEsign;
    int DEd;
    int DEm;
    double DEs;
    double RA;
    double DE;
    double x;
    double y;
    double z;
    int type;
}

class LineData
{
    int len;
    double RA[];
    double DE[];
    double x[];
    double y[];
    double z[];
}

class ConstlData
{
    double RA1;
    double DE1;
    double RA2;
    double DE2;
    double x1;
    double y1;
    double z1;
    double x2;
    double y2;
    double z2;
}

class ConstlBdy
{
    double RA;
    double DE;
    double x;
    double y;
    double z;
    String NAME3;
}

class CnameData
{
    double RA;
    double DE;
    double x;
    double y;
    double z;
    String name;
    String name3;
}

class OnameData
{
    double RA;
    double DE;
    double x;
    double y;
    double z;
    int type;
    String hpos;
    String name;
}

class Constellations3DCanvas extends Canvas implements Printable
{
        StarData[] star;
	LineData[] ralines;
	LineData[] declines;
	LineData[] eclipticlines;
	ConstlData[] constl;
	ConstlBdy[] cby;
	CnameData[] cname;
	String[] cname3;
	OnameData[] nebname;
	PgonData[][] milkyway;
	int chart;
	int[] starSort;
	float[] r;
	int n_constl;
	int n_cby;
	int[] n_mw = new int[5];
	double parallax_factor;
	boolean showneb;
	boolean showlines;

	static int Gal = 1;
	static int PN  = 2;
	static int GC  = 3;
	static int Neb = 4;
	static int SNR = 5;
	static int OC  = 6;
	static int Oth = 7;

	public Constellations3DCanvas(StarData[] star, int[] starSort,
		LineData[] ralines, LineData[] declines,
		LineData[] eclipticlines,
		ConstlData[] constl, CnameData[] cname, String[] cname3, ConstlBdy[] cby,
		OnameData[] nebname, PgonData[][] milkyway)
	{
	    int j;
	    double gamma = 1;

	    this.star = star;
	    this.starSort = starSort;
	    this.ralines = ralines;
	    this.declines = declines;
	    this.eclipticlines = eclipticlines;
	    this.constl = constl;
	    this.cname = cname;
	    this.cname3 = cname3;
	    this.cby = cby;
	    this.nebname = nebname;
	    this.milkyway = milkyway;

	    r = new float[10];
	    for (j=0; j<10; j++) r[j] = (float)Math.pow((10.f-j)/10.f,gamma);
	}

	static double h=0, w=0, x=0, y=0;
	public int print(Graphics g, PageFormat format, int page)
	{
	    Graphics2D g2;
	    int status;

	    g2 = (Graphics2D)g;

	    status = Printable.NO_SUCH_PAGE;
	    if (page == 0) {
		x = format.getImageableX();
		y = format.getImageableY();
		h = format.getImageableHeight();
		w = format.getImageableWidth();
		/*
		System.out.println("x = "+x);
		System.out.println("y = "+y);
		System.out.println("w = "+w);
		System.out.println("h = "+h);
		*/

		paint(g2);
		status = Printable.PAGE_EXISTS;
	    }
	    return status;
	}

	public void close()
	{
		// GL.close();
	}

	public void setn(int n_constl, int n_cby, int[] n_mw,
			boolean showneb, boolean showlines)
	{
	    this.n_constl = n_constl;
	    this.n_cby = n_cby;
	    this.n_mw = n_mw;
	    this.showneb = showneb;
	    this.showlines = showlines;
	}

	public void setp(double parallax_factor)
	{
	    this.parallax_factor = parallax_factor;
	}

	public void run()
	{
	    paint(getGraphics());
	}

	public void paint (Graphics g)
	{
	        double mg;
		double minx=1, maxx=-1, miny=1, maxy=-1, mid, range;
		int i, j, k, m;
		DecimalFormat flt = new DecimalFormat("###0.######");

		for (i=0; i<10000; i++) {
		    if (star[i]!=null) {
			if (star[i].constl.equals(cname3[chart])) {
			    if (star[i].y > maxy) maxy = star[i].y;
			    if (star[i].y < miny) miny = star[i].y;
			    if (star[i].x > maxx) maxx = star[i].x;
			    if (star[i].x < minx) minx = star[i].x;
			}
		    }
		}
		for (i=0; i<n_cby; i++) {
		    if (cby[i].NAME3.equals(cname3[chart])) {
			if (cby[i].y > maxy) maxy = cby[i].y;
			if (cby[i].y < miny) miny = cby[i].y;
			if (cby[i].x > maxx) maxx = cby[i].x;
			if (cby[i].x < minx) minx = cby[i].x;
		    }
		}
		maxx = maxx + 0.1*(maxx - minx);
		minx = minx - 0.1*(maxx - minx);
		maxy = maxy + 0.1*(maxy - miny);
		miny = miny - 0.1*(maxy - miny);

		/*
		if ((maxx - minx) > maxy - miny) {
		    mid = (miny + maxy)/2;
		    maxy = mid + (maxx - minx)/2;
		    miny = mid - (maxx - minx)/2;
		} else {
		    mid = (minx + maxx)/2;
		    maxx = mid + (maxy - miny)/2;
		    minx = mid - (maxy - miny)/2;
		}
		*/
		mid = cname[chart].x;
		range = maxx-mid;
		if ((mid-minx) > range) { range = mid-minx; }
		mid = cname[chart].y;
		if ((maxy-mid) > range) { range = maxy-mid; }
		if ((mid-miny) > range) { range = mid-miny; }
		maxx = cname[chart].x + range;
		minx = cname[chart].x - range;
		maxy = cname[chart].y + range;
		miny = cname[chart].y - range;

		if (x == 0) {
		    w = 468.; h = w;
		    // GLPrintable.ginit((Graphics2D) g, 72.,72.,w,h, this);
		    GL.ginit(g, 560, 560, this, true);
		} else {
		    if (w>h) { w = h; } else { h = w; }
		    // GLPrintable.ginit((Graphics2D) g, x, y, w, h, this);
		    GL.ginit(g, 560, 560, this, true);
		}
		GL.ortho2(minx, maxx, miny, maxy);
		// GL.setStroke(1f);
		System.out.println("maxx-minx = "+(maxx-minx));

		GL.color(Color.white);
		GL.clear();

		GL.setFont(new Font("Helvetica",Font.PLAIN,9));

		// GL.setComposite(AlphaComposite.SRC,1.0f);
		GL.color(Color.black);
		GL.clear();

		double xx=0,yy=0;
		boolean f;
		int jj;
		for (k=0; k<5; k++) {
		 double dx = k*parallax_factor*0.01;
		 dx = 0.0;  // disable 3D MilkyWay
		 for (jj=4; jj<5; jj++) {
		   GL.color(new Color( 0.1f+k*0.02f+jj*0.004f,
			     	     0.1f+k*0.02f+jj*0.004f,
			             0.1f+k*0.02f+jj*0.004f));
		   for (j=0; j<n_mw[k]; j++) {
		    if (milkyway[k][j] != null) {
		      double x=milkyway[k][j].x, y=milkyway[k][j].y,
			     z=milkyway[k][j].z;

		      x += dx;
		      if (z>0) { GL.circf(x,y,0.031-(jj+1)*0.004); }
		    }
		   }
		 }
		}

		GL.color(new Color( 0.4f, 0.4f, 0.0f));
		if (showlines) {
		  for (j=0; j<4; j++) {
		    int len = eclipticlines[j].len;
		    for (i=0; i<len; i++) {
			double x=eclipticlines[j].x[i],
			       y=eclipticlines[j].y[i],
			       z=eclipticlines[j].z[i];
			if (z>0){GL.move2(x,y); break;}
		    }
		    for (; i<len; i++) {
			double x=eclipticlines[j].x[i],
			       y=eclipticlines[j].y[i],
			       z=eclipticlines[j].z[i];
			if (z>=0) {GL.draw2(x,y); }
		    }
		  }
		}

		GL.color(new Color( 0.25f, 0.25f, 0.25f));
		if (showlines) {
		  for (j=0; j<12; j++) {
		    int len = ralines[j].len;
		    for (i=0; i<len; i++) {
			double x=ralines[j].x[i],
			       y=ralines[j].y[i],
			       z=ralines[j].z[i];
			if (z>0) {GL.move2(x,y); break;}
		    }
		    for (; i<len; i++) {
			double x=ralines[j].x[i],
			       y=ralines[j].y[i],
			       z=ralines[j].z[i];
			if (z>0) {GL.draw2(x,y); }
		    }
		  }
		}

		GL.color(new Color( 0.25f, 0.25f, 0.25f));
		if (showlines) {
		  for (j=0; j<11; j++) {
		    int len = declines[j].len;
		    for (i=0; i<len; i++) {
			double x=declines[j].x[i],
			       y=declines[j].y[i],
			       z=declines[j].z[i];
			if (z > 0) { GL.move2(x,y); break;}
		    }
		    for (; i<len; i++) {
			double x=declines[j].x[i],
			       y=declines[j].y[i],
			       z=declines[j].z[i];
			if (z > 0) { GL.draw2(x,y); }
		    }
		  }
		}

		// GL.setComposite(AlphaComposite.SRC_ATOP,1.0f);
		GL.color(new Color( 0.0f, 0.0f, 0.5f));
		if (showlines) {
		 for (j=0; j<n_constl; j++) {// DefaultConstL=647, ReyConstL=867
		  if (constl[j] != null) {
		    double x1=constl[j].x1, x2=constl[j].x2,
			   y1=constl[j].y1, y2=constl[j].y2,
			   z1=constl[j].z1, z2=constl[j].z2;

		    if (z1>0 || z2>0) {
			GL.move2(x1,y1); GL.draw2(x2,y2);
		    }
		  }
		 }
		}

		// GL.setComposite(AlphaComposite.SRC_ATOP,1.0f);
		GL.color(new Color( 0.0f, 0.5f, 0.5f));
		if (showlines) {
		  for (j=0; j<n_cby-1; j++) {
		    // if (!cby[j].NAME3.equals("AND")) continue;
		    double x1=cby[j].x, y1=cby[j].y, z1=cby[j].z;
		    double x2, y2, z2;
		    String name1, name2;
		    x2=cby[j+1].x; y2=cby[j+1].y; z2=cby[j+1].z;
		    name1 = cby[j].NAME3;
		    name2 = cby[j+1].NAME3;
		    if (!name2.equals(name1)) { continue; }

		    if (z1>0 && z2>0) {GL.move2(x1,y1); GL.draw2(x2,y2);}
		  }
		}

		GL.color(new Color( 1.0f, 1.0f, 0.0f));
		// GL.setFont(new Font("Helvetica",Font.PLAIN,7));
		// GL.setFont(new Font("Arial Rounded MT Bold",Font.PLAIN,7));
		// GL.setFont(new Font("Arial Unicode MS",Font.PLAIN,7));
		// GL.setFont(new Font("Arial",Font.PLAIN,7)); // nonexistent
		// GL.setFont(new Font("Courier",Font.PLAIN,7)); // ugly
		// GL.setFont(new Font("Courier New",Font.PLAIN,7));
		// GL.setFont(new Font("Dialog",Font.PLAIN,7));
		// GL.setFont(new Font("Franklin Gothic Medium",Font.PLAIN,7));
		// GL.setFont(new Font("Lucida Sans",Font.PLAIN,7));
		// GL.setFont(new Font("Times",Font.PLAIN,7)); // nonexistent
		// GL.setFont(new Font("TimesNewRoman",Font.PLAIN,7)); //none
		GL.setFont(new Font("Lucida Sans Unicode",Font.PLAIN,12));
		if (showlines) {
		 for (j=0; j<89; j++) {
		  if (cname[j] != null) {
		    double x=cname[j].x, y=cname[j].y, z=cname[j].z;
		    double xabs=Math.abs(x), yabs=Math.abs(y), zabs=Math.abs(z);
		    String hor="", vert="";

		    if (z>0 && x>minx && x<maxx && y>miny && y<maxy) {
			if (x > 0.9) {hor = "RIGHT";} else
			if (x <-0.9) {hor = "LEFT";} else
				     {hor = "CENTER";}
			if (y > 0.9) {vert = "TOP";} else
			if (y <-0.9) {vert = "BOTTOM";} else
				     {vert = "CENTER";}
			GL.drawString(cname[j].name,x,y,hor,vert);
		    }
		  }
		 }
		}

		if (showneb) {
		 for (j=0; j<110; j++) {
		  if (nebname[j] != null) {
		    double x=nebname[j].x, y=nebname[j].y, z=nebname[j].z;

		    if (z>0 && x>minx && x<maxx && y>miny && y<maxy) {
			int sgn=1;
			if (nebname[j].hpos.equals("RIGHT")) {sgn=-1;}
			double r0=0.006, r1=0.01;
			GL.color(new Color( 0.6f, 0.6f, 0.6f));
			GL.setFont(new Font("Lucida Sans Unicode",Font.PLAIN,
				                10));
			GL.drawString(nebname[j].name,x+sgn*0.01,y,
				               nebname[j].hpos,"CENTER");
			int type = nebname[j].type;
			if (type == Gal) {
			    GL.color(new Color( 0.6f, 0.0f, 0.0f));
			    GL.fillArc(x-r1,y-r0,x+r1,y+r0, 0,360);
			} else
			if (type == PN) {
			    GL.color(new Color( 0.0f, 0.6f, 0.0f));
			    GL.move2(x-r1,y);
			    GL.draw2(x+r1,y);
			    GL.circf(x,y,r0);
			} else
			if (type == GC) {
			    GL.color(new Color( 0.6f, 0.6f, 0.0f));
			    GL.circf(x,y,r1);
			    GL.color(new Color( 0.0f, 0.0f, 0.0f));
			    GL.move2(x-r1,y);
			    GL.draw2(x+r1,y);
			    GL.move2(x,y-r1);
			    GL.draw2(x,y+r1);
			} else
			if (type == Neb) {
			    GL.color(new Color( 0.0f, 0.6f, 0.0f));
			    GL.circf(x,y,r1);
			} else
			if (type == SNR) {
			    GL.color(new Color( 0.0f, 0.6f, 0.0f));
			    GL.circf(x,y,r1);
			} else
			if (type == OC) {
			    GL.color(new Color( 0.6f, 0.6f, 0.0f));
			    GL.circf(x,y,r1);
			} else
			if (type == Oth) {
			    GL.color(new Color( 0.0f, 0.6f, 0.0f));
			    GL.circf(x,y,r1);
			}
		    }
		  }
		 }
		}

		for (k=0; k<10000; k++) {
		    j = starSort[k];
		    if (star[j] != null) {
			/*
			if (star[j].name!=null) {
			if (star[j].name.equals("VEGA")||
			    star[j].name.equals("ALTAIR")) {
			    System.out.println(star[j].name+": "
				              +star[j].parallax);
			}
			}
			*/
			double mag, absmag=star[j].absmag;
			double x=star[j].x, y=star[j].y, z=star[j].z;
		        double dx = parallax_factor*star[j].parallax;
			mag = absmag + 5*(Math.log10(1/star[j].parallax)-1);
			if (z > 0) {
			    starf(x,y,mag,star[j].SpectralClass,
				       star[j].parallax);
			    if ((mag < 1.5||star[j].origmag < 1.5)
				    && star[j].name!=null) {
				GL.color(Color.white);
				GL.setFont(new Font("Helvetica",Font.PLAIN,10));
				GL.drawString(star[j].name,
				       0.01+x+dx,y,"LEFT","CENTER");
			    }
			}
		    }
		}
		GL.color(Color.white);
		GL.rectf(-1.5,-1.5, 1.5, miny);
		GL.rectf(-1.5,maxy, 1.5, 1.5);
		GL.rectf(-1.5,-1.5,minx, 1.5);
		GL.rectf(maxx,-1.5, 1.5, 1.5);

		GL.swapbuffers();
	}

	public void starf(double x, double y, double mag, String Class,
		                              double parallax)
	{
	    int j;
	    Color c;
	    float g;
	    double mg;
	    x += parallax_factor*parallax;
	    mg = (7.0-mag)*0.002;
	    // default compositing rule is SRC_OVER.  The alpha channel
	    // formula is A = A_s + A_d * (1 - A_s)
	    for (j=0; j<10; j++) {
		g = 1.f/(10-j);
		// c = new Color(1.0f,1.0f,1.0f,g);
	        if (Class.matches("W")){c = new Color(0.62f,0.71f,1.0f,g);}
	        else if (Class.matches("O")){c=new Color(0.62f,0.71f,1.0f,g);}
	        else if (Class.matches("B")){c=new Color(0.70f,0.77f,1.0f,g);}
	        else if (Class.matches("A")){c=new Color(0.77f,0.82f,1.0f,g);}
	        else if (Class.matches("F")){c=new Color(0.95f,0.95f,1.0f,g);}
	        else if (Class.matches("G")){c=new Color(1.0f,0.92f,0.84f,g);}
	        else if (Class.matches("K")){c=new Color(1.0f,0.89f,0.77f,g);}
	        else if (Class.matches("M")){c=new Color(1.0f,0.84f,0.63f,g);}
	        else if (Class.matches("C")){c=new Color(1.0f,0.84f,0.63f,g);}
	        else if (Class.matches("S")){c=new Color(1.0f,0.84f,0.63f,g);}
	        else {c = new Color(1.0f,1.0f,1.0f,g);}

		GL.color(c);
		GL.circf(x,y,r[j]*mg);
	    }
	}
}
