package es.upm.emse.absd.team2;

import lombok.Getter;

/**
 * An implementation of a Hexagon Grid based on the definition of the project pdf
 * Since the definition, map generator and interface work on a 1based index this implementation is also 1based
 * (1,1) is top left corner of grid, map generator only generates maps with even height
 * Example Grid:
 * (1,1)   (1,3)
 *    (2,2)   (2,4)
 * (3,1)   (3,3)
 *    (4,2)   (4,4)
 */
public class HexGrid {

    @Getter
    private final int rows;
    @Getter
    private final int cols;
    private final Hex[][] grid;
    public HexGrid(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;

        // +1 to allow 1-based indexing
        this.grid = new Hex[rows + 1][cols + 1];

        // Populate only valid hex cells based on staggered layout
        for (int r = 1; r <= rows; r++) {
            for (int c = 1; c <= cols; c++) {
                if (isValidHex(r, c)) {
                    grid[r][c] = new Hex(r, c);
                }
            }
        }
    }

    // Determines if a hex cell should exist in the staggered layout
    private boolean isValidHex(int row, int col) {
        return (row % 2 != 0 && col % 2 != 0) || (row % 2 == 0 && col % 2 == 0);
    }

    public boolean isHexPresent(int row, int col) {
        return inBounds(row, col) && grid[row][col] != null;
    }

    private boolean inBounds(int row, int col) {
        return row >= 1 && row <= rows && col >= 1 && col <= cols;
    }

    public void printGrid() {
        for (int r = 1; r <= rows; r++) {
            if (r % 2 == 0) {
                System.out.print("   "); // offset even rows
            }
            for (int c = 1; c <= cols; c++) {
                if (grid[r][c] != null) {
                    System.out.print(grid[r][c] + "   ");
                }
            }
            System.out.println();
        }
    }

    public Hex getHex(int row, int col) {
        if (inBounds(row, col)) {
            return grid[row][col];
        }
        return null;
    }

    // Inner Hex class
    @Getter
    public static class Hex {
        private final int row;
        private final int col;
        private String resource;
        private int amount;
        private int goldPercentage;

        public Hex(int row, int col) {
            this.row = row;
            this.col = col;
        }

        public void setResource(String resourceType, int resourceAmount, int goldPercentage) {
            this.resource = resourceType;
            this.amount = resourceAmount;
            this.goldPercentage = goldPercentage;
        }

        @Override
        public String toString() {
            String amountpossible = "";
            if (!resource.equals("Ground")){
                amountpossible = ": " + amount + " units,";
            }
            return "(" + row + "," + col + ") " + resource +" " + amountpossible + (goldPercentage == 0 ? "" : " gold: " + goldPercentage + "%");
        }
    }
}
