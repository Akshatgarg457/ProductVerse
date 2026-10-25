import { useEffect, useState, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import * as fabric from 'fabric';
import Button from '../../components/common/Button';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { fetchProduct } from '../../services/products';
import { saveDesign, updateDesign } from '../../services/designs';
import { getApiErrorMessage } from '../../utils/apiError';
import PreviewPanel2D3D from '../../components/design/PreviewPanel2D3D';
import DesignToolbar from '../../components/design/DesignToolbar';
import ProductCustomizer from '../../components/design/ProductCustomizer';
import DesignElementsPanel from '../../components/design/DesignElementsPanel';
import AIDesignGenerator from '../../components/design/AIDesignGenerator';
import './EnhancedDesignWorkspace.css';

function EnhancedDesignWorkspace({ initialDesign, initialCanvasJson, initialProductId }) {
  const navigate = useNavigate();
  const { user } = useAuth();
  const { theme } = useTheme();
  const canvasRef = useRef(null);
  const fabricCanvasRef = useRef(null);

  // State Management
  const [product, setProduct] = useState(null);
  const [productLoading, setProductLoading] = useState(true);
  const [productError, setProductError] = useState('');

  const [canvas, setCanvas] = useState(null);
  const [selectedElement, setSelectedElement] = useState(null);
  const [drawingMode, setDrawingMode] = useState(false);

  const [design, setDesign] = useState(initialDesign);
  const [designName, setDesignName] = useState(initialDesign?.name || 'Untitled Design');

  const [productCustomization, setProductCustomization] = useState({
    color: '#FFFFFF',
    size: null,
    variant: null,
    shape: 'standard',
  });

  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState('');
  const [saveSuccess, setSaveSuccess] = useState(false);

  const [showElementsPanel, setShowElementsPanel] = useState(true);
  const [showCustomizerPanel, setShowCustomizerPanel] = useState(true);
  const [showAIPanel, setShowAIPanel] = useState(false);

  // Load Product
  useEffect(() => {
    if (!initialProductId) return;

    const loadProduct = async () => {
      try {
        setProductLoading(true);
        const data = await fetchProduct(initialProductId);
        setProduct(data);
        setProductError('');
      } catch (err) {
        setProductError('Failed to load product');
        console.error(err);
      } finally {
        setProductLoading(false);
      }
    };

    loadProduct();
  }, [initialProductId]);

  // Initialize Fabric Canvas
  useEffect(() => {
    if (!canvasRef.current) return;

    const fabricCanvas = new fabric.Canvas(canvasRef.current, {
      width: 600,
      height: 700,
      backgroundColor: '#f5f5f5',
      preserveObjectStacking: true,
    });

    fabricCanvasRef.current = fabricCanvas;
    setCanvas(fabricCanvas);

    // Load initial design if provided
    if (initialCanvasJson) {
      fabricCanvas.loadFromJSON(initialCanvasJson, () => {
        fabricCanvas.renderAll();
      });
    }

    // Canvas event listeners
    fabricCanvas.on('object:selected', (e) => {
      setSelectedElement(e.selected?.[0] || null);
    });

    fabricCanvas.on('object:modified', () => {
      setSelectedElement(null);
    });

    fabricCanvas.on('selection:cleared', () => {
      setSelectedElement(null);
    });

    return () => {
      fabricCanvas.dispose();
    };
  }, [initialCanvasJson]);

  // Handle text addition
  const addText = (text = 'Click to edit') => {
    if (!canvas) return;

    const fabricText = new fabric.IText(text, {
      left: 100,
      top: 100,
      fontSize: 24,
      fill: '#000000',
      fontFamily: 'Arial',
    });

    canvas.add(fabricText);
    canvas.setActiveObject(fabricText);
    canvas.renderAll();
  };

  // Handle image upload
  const handleImageUpload = (e) => {
    const file = e.target.files?.[0];
    if (!file || !canvas) return;

    const reader = new FileReader();
    reader.onload = (event) => {
      fabric.Image.fromURL(event.target.result, (img) => {
        img.scale(0.5);
        img.set({ left: 100, top: 100 });
        canvas.add(img);
        canvas.renderAll();
      });
    };
    reader.readAsDataURL(file);
  };

  // Delete selected element
  const deleteElement = () => {
    if (!selectedElement || !canvas) return;

    canvas.remove(selectedElement);
    canvas.renderAll();
    setSelectedElement(null);
  };

  // Save design
  const handleSaveDesign = async () => {
    if (!canvas || !user) {
      setSaveError('Cannot save design');
      return;
    }

    try {
      setSaving(true);
      setSaveError('');

      const canvasJson = JSON.stringify(canvas.toJSON());

      const designData = {
        name: designName || 'Untitled Design',
        designData: canvasJson,
        productId: product?.id,
        visibility: 'PRIVATE',
        thumbnailUrl: canvas.toDataURL({ format: 'png', quality: 0.5, multiplier: 0.5 }),
      };

      let savedDesign;
      if (design?.id) {
        savedDesign = await updateDesign(design.id, designData);
      } else {
        savedDesign = await saveDesign(designData);
        setDesign(savedDesign);
      }

      setSaveSuccess(true);
      setTimeout(() => setSaveSuccess(false), 3000);
    } catch (err) {
      setSaveError(getApiErrorMessage(err) || 'Failed to save design');
      console.error(err);
    } finally {
      setSaving(false);
    }
  };

  // Render loading state
  if (productLoading) {
    return (
      <div className={`enhanced-workspace theme-${theme} loading`}>
        <div className="workspace-loading">
          <div className="spinner"></div>
          <p>Loading product...</p>
        </div>
      </div>
    );
  }

  if (productError) {
    return (
      <div className={`enhanced-workspace theme-${theme} error`}>
        <div className="workspace-error">
          <h2>Cannot Load Product</h2>
          <p>{productError}</p>
          <div className="error-actions">
            <Button onClick={() => navigate('/design-studio')} variant="primary">
              Select Another Product
            </Button>
            <Button onClick={() => navigate('/')} variant="outline">
              Go Home
            </Button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className={`enhanced-workspace theme-${theme}`}>
      {/* Header */}
      <div className="workspace-header">
        <div className="workspace-header-left">
          <Button
            onClick={() => navigate('/design-studio')}
            variant="ghost"
            size="sm"
            className="back-button"
          >
            ← Back
          </Button>
          <div className="design-info">
            <input
              type="text"
              className="design-name-input"
              value={designName}
              onChange={(e) => setDesignName(e.target.value)}
              placeholder="Design Name"
            />
            {product && <span className="product-name">{product.name}</span>}
          </div>
        </div>

        <div className="workspace-header-actions">
          {saveSuccess && <span className="save-success">✓ Design Saved</span>}
          {saveError && <span className="save-error">{saveError}</span>}
          <Button
            onClick={handleSaveDesign}
            variant="primary"
            disabled={saving}
            size="sm"
          >
            {saving ? 'Saving...' : 'Save Design'}
          </Button>
          <Button
            onClick={() => navigate('/designs')}
            variant="outline"
            size="sm"
          >
            My Designs
          </Button>
        </div>
      </div>

      <div className="workspace-content">
        {/* Left Sidebar - Tools & Elements */}
        <div className="workspace-sidebar workspace-sidebar-left">
          <DesignToolbar
            canvas={canvas}
            onAddText={addText}
            onDeleteElement={deleteElement}
            selectedElement={selectedElement}
            onDrawingModeChange={setDrawingMode}
            drawingMode={drawingMode}
            onImageUpload={handleImageUpload}
            showElementsPanel={showElementsPanel}
            onToggleElementsPanel={() => setShowElementsPanel(!showElementsPanel)}
            onToggleAIPanel={() => setShowAIPanel(!showAIPanel)}
            showAIPanel={showAIPanel}
          />

          {/* Elements Panel */}
          {showElementsPanel && (
            <div className="elements-panel">
              <DesignElementsPanel
                canvas={canvas}
                selectedElement={selectedElement}
                onElementSelect={(el) => {
                  if (canvas) {
                    canvas.setActiveObject(el);
                    canvas.renderAll();
                    setSelectedElement(el);
                  }
                }}
              />
            </div>
          )}

          {/* AI Panel */}
          {showAIPanel && (
            <div className="ai-panel">
              <AIDesignGenerator
                canvas={canvas}
                onDesignGenerated={() => {
                  // Design added to canvas
                }}
              />
            </div>
          )}
        </div>

        {/* Center - Canvas & Previews */}
        <div className="workspace-center">
          <div className="canvas-area">
            <canvas ref={canvasRef} className="fabric-canvas"></canvas>
          </div>

          {/* Preview Panel - 2D & 3D */}
          <div className="preview-area">
            <PreviewPanel2D3D
              product={product}
              canvasJson={canvas ? JSON.stringify(canvas.toJSON()) : null}
              customization={productCustomization}
              designThumbnail={canvas?.toDataURL()}
            />
          </div>
        </div>

        {/* Right Sidebar - Product Customization */}
        <div className="workspace-sidebar workspace-sidebar-right">
          {showCustomizerPanel && product && (
            <ProductCustomizer
              product={product}
              customization={productCustomization}
              onCustomizationChange={setProductCustomization}
              onTogglePanel={() => setShowCustomizerPanel(!showCustomizerPanel)}
            />
          )}
        </div>
      </div>
    </div>
  );
}

export default EnhancedDesignWorkspace;
