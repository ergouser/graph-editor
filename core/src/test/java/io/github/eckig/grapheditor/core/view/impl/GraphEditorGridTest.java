package io.github.eckig.grapheditor.core.view.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;

import org.junit.BeforeClass;
import org.junit.Test;

import javafx.application.Platform;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Rectangle;

/**
 * The grid is one pattern-filled rectangle whatever its size, and its tile is one grid cell, drawn at the grid's
 * on-screen resolution in the grid colour.
 */
public class GraphEditorGridTest
{

    private static final double TOLERANCE = 0.02;

    @BeforeClass
    public static void startFx() throws InterruptedException
    {
        final CountDownLatch started = new CountDownLatch(1);
        try
        {
            Platform.startup(started::countDown);
        }
        catch (final IllegalStateException alreadyStarted)
        {
            started.countDown();
        }
        assertTrue("JavaFX did not start", started.await(30, TimeUnit.SECONDS));
    }

    private static <T> T onFx(final Callable<T> work) throws Exception
    {
        final FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(30, TimeUnit.SECONDS);
    }

    private static Image tile(final GraphEditorGrid grid)
    {
        return grid.getPattern().getImage();
    }

    private static void assertColour(final String what, final Color expected, final Color actual)
    {
        assertEquals(what + " red", expected.getRed(), actual.getRed(), TOLERANCE);
        assertEquals(what + " green", expected.getGreen(), actual.getGreen(), TOLERANCE);
        assertEquals(what + " blue", expected.getBlue(), actual.getBlue(), TOLERANCE);
        assertEquals(what + " opacity", expected.getOpacity(), actual.getOpacity(), TOLERANCE);
    }

    @Test
    public void resizing_many_times_leaves_one_rectangle_the_last_size() throws Exception
    {
        onFx(() -> {
            final GraphEditorGrid grid = new GraphEditorGrid();
            final ImagePattern before = grid.getPattern();
            for (int i = 1; i <= 50; i++)
            {
                grid.resize(1000 + 100 * i, 500 + 50 * i);
            }
            assertEquals(1, grid.getChildrenUnmodifiable().size());
            final Rectangle rectangle = (Rectangle) grid.getChildrenUnmodifiable().get(0);
            assertEquals(6000, rectangle.getWidth(), 0);
            assertEquals(3000, rectangle.getHeight(), 0);
            assertSame("a resize keeps the tile", before, grid.getPattern());
            return null;
        });
    }

    @Test
    public void the_tile_is_one_cell_with_its_line_on_the_bottom_and_right_edges() throws Exception
    {
        onFx(() -> {
            final GraphEditorGrid grid = new GraphEditorGrid();
            grid.setGridSpacing(10);
            final ImagePattern pattern = grid.getPattern();
            assertEquals(10, pattern.getWidth(), 0);
            assertEquals(10, pattern.getHeight(), 0);
            assertEquals(0, pattern.getX(), 0);
            assertEquals(0, pattern.getY(), 0);
            assertTrue(!pattern.isProportional());

            final Image tile = tile(grid);
            assertEquals(10, tile.getWidth(), 0);
            assertEquals(10, tile.getHeight(), 0);
            final PixelReader pixels = tile.getPixelReader();
            final Color line = Color.rgb(222, 248, 255);
            for (int i = 0; i < 10; i++)
            {
                assertColour("right column at " + i, line, pixels.getColor(9, i));
                assertColour("bottom row at " + i, line, pixels.getColor(i, 9));
            }
            for (int y = 0; y < 9; y++)
            {
                for (int x = 0; x < 9; x++)
                {
                    assertEquals("inside the cell at " + x + "," + y, 0, pixels.getColor(x, y).getOpacity(), 0);
                }
            }
            return null;
        });
    }

    @Test
    public void the_css_grid_colour_draws_the_lines() throws Exception
    {
        onFx(() -> {
            final GraphEditorGrid grid = new GraphEditorGrid();
            grid.setGridSpacing(10);
            grid.setStyle("-grid-color: lavender;");
            new Scene(new Group(grid));
            grid.applyCss();
            assertColour("line", Color.LAVENDER, tile(grid).getPixelReader().getColor(9, 0));
            return null;
        });
    }

    @Test
    public void a_new_spacing_draws_a_new_tile() throws Exception
    {
        onFx(() -> {
            final GraphEditorGrid grid = new GraphEditorGrid();
            grid.setGridSpacing(10);
            final ImagePattern before = grid.getPattern();
            grid.setGridSpacing(25);
            assertNotSame(before, grid.getPattern());
            assertEquals(25, grid.getPattern().getWidth(), 0);
            assertEquals(25, tile(grid).getWidth(), 0);
            return null;
        });
    }

    @Test
    public void zoomed_in_the_tile_has_the_on_screen_resolution_and_a_wider_line() throws Exception
    {
        onFx(() -> {
            final GraphEditorGrid grid = new GraphEditorGrid();
            grid.setGridSpacing(10);
            final Group zoom = new Group(grid);
            new Scene(new Group(zoom));
            zoom.setScaleX(2);
            zoom.setScaleY(2);
            assertEquals("the pattern stays in grid units", 10, grid.getPattern().getWidth(), 0);
            final Image tile = tile(grid);
            assertEquals(20, tile.getWidth(), 0);
            final PixelReader pixels = tile.getPixelReader();
            assertEquals(1, pixels.getColor(19, 0).getOpacity(), 0);
            assertEquals(1, pixels.getColor(18, 0).getOpacity(), 0);
            assertEquals(0, pixels.getColor(17, 0).getOpacity(), 0);
            return null;
        });
    }

    @Test
    public void zoomed_out_the_line_stays_one_pixel_and_fades() throws Exception
    {
        onFx(() -> {
            final GraphEditorGrid grid = new GraphEditorGrid();
            grid.setGridSpacing(10);
            final Group zoom = new Group(grid);
            new Scene(new Group(zoom));
            zoom.setScaleX(0.5);
            zoom.setScaleY(0.5);
            final Image tile = tile(grid);
            assertEquals(5, tile.getWidth(), 0);
            final PixelReader pixels = tile.getPixelReader();
            assertEquals(0.5, pixels.getColor(4, 0).getOpacity(), TOLERANCE);
            assertEquals(0, pixels.getColor(3, 0).getOpacity(), 0);
            return null;
        });
    }

    @Test
    public void scrolling_keeps_the_tile() throws Exception
    {
        onFx(() -> {
            final GraphEditorGrid grid = new GraphEditorGrid();
            final Group pan = new Group(grid);
            new Scene(new Group(pan));
            final ImagePattern before = grid.getPattern();
            for (int i = 0; i < 20; i++)
            {
                pan.setTranslateX(-37.5 * i);
                pan.setTranslateY(-12.25 * i);
                grid.getLocalToSceneTransform();
            }
            assertSame(before, grid.getPattern());
            return null;
        });
    }
}
