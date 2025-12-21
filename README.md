# Star Charts - 3D Constellation Viewer

Part of [Prof. Robert Vanderbei's Java Applications](https://pubino.github.io/vanderbei-apps#starcharts-sim).

A Java application for visualizing constellations in 3D with stereoscopic parallax effects by Prof. Robert Vanderbei, Princeton University.

## Overview

This application displays star charts with true 3D depth perception. Stars are rendered at their actual distances, allowing you to see parallax effects as if viewing the night sky from different vantage points in space.

## Features

- **3D Stereoscopic View**: Side-by-side stereo display with adjustable parallax
- **88 Constellations**: All IAU-recognized constellations with boundary lines
- **Milky Way Visualization**: Multiple layers of galactic structure
- **Nebulae Display**: Toggle visibility of nebulae, galaxies, and star clusters
- **Coordinate Grid**: RA/Dec grid overlay option
- **Star Catalog**: Thousands of stars with proper magnitude and spectral class
- **Interactive Navigation**: Previous/Next buttons to cycle through constellations

## Requirements

- Java 14+ (for running the JAR)
- Java 14+ with `jpackage` (for building macOS app bundle)

## Building

```bash
# Build the JAR file
make jar

# Build macOS .app bundle (unsigned)
make app
```

## Running

```bash
# Run the JAR
make run

# Or run directly
java -jar dist/StarCharts.jar
```

## Usage

1. Select a constellation from the dropdown menu
2. Adjust the parallax factor to change the 3D depth effect
3. Use the "Sun Distance" parameter to simulate viewing from different distances
4. Toggle Milky Way and Nebulae visibility with the dropdown options
5. Use Prev/Next buttons to cycle through constellations
6. Click "Show" to center on the selected constellation

## Controls

- **Selection**: Choose a constellation to display
- **Parallax**: Adjust the stereo separation (higher = more 3D depth)
- **Sun Dist**: Simulated viewing distance from the Sun
- **Show/Hide Neb**: Toggle nebulae, galaxies, and clusters
- **Show/Hide Lines**: Toggle coordinate grid lines
- **Prev/Next**: Navigate through constellations sequentially

## Data Files

The application includes comprehensive astronomical data:
- Star catalog with positions, magnitudes, and spectral classes
- Constellation boundary definitions
- Constellation line patterns
- Milky Way contour data (5 brightness levels)
- Nebula and deep-sky object catalog

## Project Structure

```
starcharts-sim/
├── StarCharts/
│   ├── Constellations3D.java  # Main application
│   └── data/
│       ├── catalog            # Star catalog
│       ├── CONSTLABEL.CLA     # Constellation labels
│       ├── DefaultConstL.cln  # Constellation lines
│       ├── constb.cby         # Constellation boundaries
│       ├── NebulaNames.txt    # Deep-sky objects
│       └── mw_sh*.dat         # Milky Way contours
├── myutil/
│   ├── AppletFrame.java       # Applet-to-Frame wrapper
│   ├── Format.java            # Number formatting
│   ├── GL.java                # Graphics library helpers
│   ├── GridPanel.java         # Grid layout panel
│   └── SL.java                # String parsing utilities
├── Makefile                   # Build configuration
└── .github/workflows/         # CI/CD configuration
```

## Technical Details

The 3D effect is achieved by:
1. Converting star positions from RA/Dec to Cartesian coordinates
2. Applying parallax based on each star's measured parallax angle
3. Rendering left and right eye views with slight horizontal offset
4. Cross-eye or parallel viewing reveals true 3D depth

Stars closer to Earth show greater parallax shift, creating an accurate representation of stellar distances.
