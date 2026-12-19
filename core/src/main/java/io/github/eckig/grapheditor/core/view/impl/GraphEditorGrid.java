package io.github.eckig.grapheditor.core.view.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.eckig.grapheditor.core.DefaultGraphEditor;
import io.github.eckig.grapheditor.utils.GraphEditorProperties;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.DoublePropertyBase;
import javafx.beans.value.ObservableValue;
import javafx.css.CssMetaData;
import javafx.css.StyleConverter;
import javafx.css.Styleable;
import javafx.css.StyleableObjectProperty;
import javafx.css.StyleableProperty;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Rectangle;
import javafx.stage.Window;

/**
 * The alignment grid that appears in the background of the editor.
 *
 * <p>
 * The grid is one rectangle filled with a repeating tile, one grid cell with a line along its bottom and right
 * edges, so it costs the same to draw at any size: the renderer paints it as a texture rather than rasterizing
 * a line per row and column. The tile is drawn at the resolution the grid has on screen (zoom times the
 * window's render scale), so its lines stay sharp, and is redrawn only when that resolution, the spacing or the
 * colour changes.
 * </p>
 */
public class GraphEditorGrid extends Region
{

    private static final String STYLE_CLASS = "graph-editor-grid";
    private static final String GRID_COLOR_SELECTOR = "-grid-color";
    private static final String GRID_COLOR_PROPERTY_NAME = "gridColor";

    private static final Color DEFAULT_GRID_COLOR = Color.rgb(222, 248, 255);

    /** A change of on-screen scale smaller than this keeps the current tile. */
    private static final double SCALE_TOLERANCE = 1e-3;

    /** The tile's side never exceeds this many pixels, whatever the zoom. */
    private static final int MAX_TILE_PIXELS = 1024;

    private final Rectangle mGrid = new Rectangle();

    /** The device pixels per grid unit the current tile was drawn for; 0 before the first tile. */
    private double mTileScale;

    /** The window's render scale, held so the listener on it stays registered. */
    private final ObservableValue<Number> mRenderScale = sceneProperty().flatMap(Scene::windowProperty)
            .flatMap(Window::renderScaleXProperty);

    private final StyleableObjectProperty<Color> mGridColor = new StyleableObjectProperty<Color>(DEFAULT_GRID_COLOR)
    {

        @Override
        public CssMetaData<? extends Styleable, Color> getCssMetaData()
        {
            return StyleableProperties.GRID_COLOR;
        }

        @Override
        public Object getBean()
        {
            return GraphEditorGrid.this;
        }

        @Override
        public String getName()
        {
            return GRID_COLOR_PROPERTY_NAME;
        }

        @Override
        protected void invalidated()
        {
            drawTile(screenScale());
        }
    };

    private final DoubleProperty mGridSpacing = new DoublePropertyBase(GraphEditorProperties.DEFAULT_GRID_SPACING)
    {

        @Override
        public Object getBean()
        {
            return GraphEditorGrid.this;
        }

        @Override
        public String getName()
        {
            return "gridSpacing";
        }

        @Override
        protected void invalidated()
        {
            drawTile(screenScale());
        }

    };

    /**
     * Creates a new grid manager. Only one instance should exist per
     * {@link DefaultGraphEditor} instance.
     */
    public GraphEditorGrid()
    {
        // The grid should under NO circumstances interfere with (a) the layout
        // of its parent, or (b) mouse events.
        setManaged(false);
        setMouseTransparent(true);
        getStyleClass().add(STYLE_CLASS);
        mGrid.setMouseTransparent(true);
        getChildren().add(mGrid);
        localToSceneTransformProperty().addListener((observable, oldValue, newValue) -> redrawTileIfScaleChanged());
        mRenderScale.addListener((observable, oldValue, newValue) -> redrawTileIfScaleChanged());
        drawTile(screenScale());
    }

    @Override
    public void resize(double pWidth, double pHeight)
    {
        super.resize(pWidth, pHeight);
        mGrid.setWidth(pWidth);
        mGrid.setHeight(pHeight);
    }

    /**
     * The fill the grid is painted with: one grid cell, repeated.
     *
     * @return the grid's {@link ImagePattern}
     */
    ImagePattern getPattern()
    {
        return (ImagePattern) mGrid.getFill();
    }

    /**
     * The device pixels one grid unit covers on screen: the scale from the grid to its scene, times the window's
     * render scale. 1 while the grid is not in a window.
     */
    double screenScale()
    {
        final double sceneScale = Math.hypot(getLocalToSceneTransform().getMxx(), getLocalToSceneTransform().getMyx());
        final Number renderScale = mRenderScale.getValue();
        final double scale = sceneScale * (renderScale == null ? 1 : renderScale.doubleValue());
        return scale > 0 && Double.isFinite(scale) ? scale : 1;
    }

    private void redrawTileIfScaleChanged()
    {
        final double scale = screenScale();
        if (Math.abs(scale - mTileScale) > SCALE_TOLERANCE * mTileScale)
        {
            drawTile(scale);
        }
    }

    /**
     * Draws the tile for the given on-screen scale and fills the grid with it.
     *
     * <p>
     * A grid line is the last pixel row and column of the cell, where a 1-unit stroke centred half a pixel inside
     * the cell's edge would fall. Below a scale of 1 the line stays one device pixel wide and fades instead, as a
     * thinner stroke would.
     * </p>
     *
     * @param scale
     *            the device pixels per grid unit
     */
    private void drawTile(final double scale)
    {
        final double spacing = getGridSpacing();
        if (!(spacing > 0) || !Double.isFinite(spacing))
        {
            mGrid.setFill(null);
            return;
        }
        mTileScale = scale;
        final int size = (int) Math.max(1, Math.min(MAX_TILE_PIXELS, Math.round(spacing * scale)));
        final int line = (int) Math.max(1, Math.min(size, Math.round(scale)));
        final Color colour = mGridColor.get() == null ? DEFAULT_GRID_COLOR : mGridColor.get();
        final Color lineColour = scale >= 1 ? colour : colour.deriveColor(0, 1, 1, scale);

        final WritableImage tile = new WritableImage(size, size);
        final PixelWriter pixels = tile.getPixelWriter();
        for (int y = 0; y < size; y++)
        {
            for (int x = 0; x < size; x++)
            {
                if (x >= size - line || y >= size - line)
                {
                    pixels.setColor(x, y, lineColour);
                }
            }
        }
        mGrid.setFill(new ImagePattern(tile, 0, 0, spacing, spacing, false));
    }

    /**
     * Gets the current grid spacing in pixels.
     *
     * @return the current grid spacing
     */
    public double getGridSpacing()
    {
        return mGridSpacing.get();
    }

    /**
     * Sets the grid spacing to be used if the grid is visible and/or
     * snap-to-grid is enabled.
     *
     * <p>
     * Integer values are recommended to avoid sub-pixel positioning effects.
     * </p>
     *
     * @param gridSpacing
     *            the grid spacing to be used
     */
    public void setGridSpacing(final double gridSpacing)
    {
        mGridSpacing.set(gridSpacing);
    }

    /**
     * Gets the grid spacing property.
     *
     * @return the grid spacing {@link DoubleProperty}.
     */
    public DoubleProperty gridSpacingProperty()
    {
        return mGridSpacing;
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData()
    {
        return StyleableProperties.STYLEABLES;
    }

    /**
     * Helper class for styling properties of the grid via CSS.
     *
     * <p>
     * Currently only the grid color is styled in this way.
     * </p>
     */
    private static class StyleableProperties
    {

        private static final CssMetaData<GraphEditorGrid, Color> GRID_COLOR = new CssMetaData<GraphEditorGrid, Color>(GRID_COLOR_SELECTOR,
                StyleConverter.getColorConverter())
        {

            @Override
            public boolean isSettable(final GraphEditorGrid node)
            {
                return !node.mGridColor.isBound();
            }

            @Override
            public StyleableProperty<Color> getStyleableProperty(final GraphEditorGrid node)
            {
                return node.mGridColor;
            }
        };

        private static final List<CssMetaData<? extends Styleable, ?>> STYLEABLES;

        static
        {
            final List<CssMetaData<? extends Styleable, ?>> styleables = new ArrayList<>(Node.getClassCssMetaData());
            styleables.add(GRID_COLOR);
            STYLEABLES = Collections.unmodifiableList(styleables);
        }
    }
}
