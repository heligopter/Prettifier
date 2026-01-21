# Itinerary Prettifier

A Java command-line tool that converts administrator-formatted flight itineraries into a customer-friendly format.

## Features

- **Airport Code Conversion**: Converts IATA (#XXX) and ICAO (##XXXX) codes to airport names.
- **City Name Conversion**: Converts IATA and ICAO codes to city names when input is `*#XXX` or `*##XXXX`.
- **Date/Time Formatting**: Converts ISO 8601 timestamps into a customer-friendly format.
- **Whitespace Cleanup**: Trims excessive blank lines down to 2, converts control characters like `\f`, `\v`, `\r` into newline.
- **Robust Error Handling**: Validates inputs and provides clear error messages.

### Usage
```bash
java Prettifier.java ./input.txt ./output.txt ./airport-lookup.csv
```

### Help
```bash
java Prettifier.java -h
```
or
```bash
java Prettifier.java -help
```

## Date and Time Formats

The tool recognizes these patterns in your input:

- **Dates**: `D(2025-04-20T08:30+02:00)` → `20 Apr 2025`
- **12-hour Time**: `T12(2025-04-20T14:30-05:00)` → `2:30 PM (-05:00)`
- **24-hour Time**: `T24(2025-04-20T19:15Z)` → `19:15 (+00:00)`

## Airport Code Formats

- **IATA Codes**: `#LAX` → `Los Angeles International Airport`
- **ICAO Codes**: `##EGLL` → `London Heathrow Airport`
- **City Names**: `*#LAX` → `Los Angeles`, `*##EGLL` → `London`

## Airport Lookup CSV Format

The CSV file must contain these columns and a header:
- `name` - Full airport name
- `iso_country` - Country code
- `municipality` - City name
- `icao_code` - 4-letter ICAO code
- `iata_code` - 3-letter IATA code
- `coordinates` - Geographic coordinates

CSV File Example:
```csv
name,iso_country,municipality,icao_code,iata_code,coordinates
Los Angeles International Airport,US,Los Angeles,KLAX,LAX,33.942536,-118.408075
London Heathrow Airport,GB,London,EGLL,LHR,51.4706,-0.461941
```

## Testing

Use the provided sample files:

```bash
# Compile the Java class file
javac Prettifier.java

# Convert data from input.txt
java Prettifier input.txt output.txt airport-lookup.csv

# Display the output
cat output.txt
```

## Example Transformation

**Input:**
```
Your flight info:\n
Date : D(2007-04-05T12:30−02:00)
Departure from ##AYCH : T24(2007-04-05T17:30−02:00)
Arrival to *#HAJ : T12(2007-04-05T13:30−02:00)
```

**Output:**
```
Your flight info:
Date : 05 Apr 2007
Departure from Chimbu Airport : 17:30 (-02:00)
Arrival to Hannover : 01:30PM (-02:00)
```
