# CustomMarket Frontend - Quick Start Guide

## 🚀 Getting Started (5 Minutes)

### 1. Install Dependencies
```bash
cd custommarket-frontend
npm install
```

### 2. Start Development Server
```bash
npm run dev
```

Visit: `http://localhost:5173`

### 3. Access the Design Studio
1. Register/Login at `/register` or `/login`
2. Navigate to `/design-studio`
3. Select a product to customize
4. Start designing!

---

## 🎨 Design Studio Features

### Left Panel: Design Tools
- **✎ Add Text** - Insert text elements
- **🖼 Upload Image** - Add images from your device
- **✏ Draw** - Freehand drawing on canvas
- **🗑 Delete** - Remove selected elements
- **≡ Elements** - View and manage layers
- **🤖 AI Studio** - Generate designs with AI

### Center: Canvas & Previews
- **Top:** Fabric.js canvas editor (2D design)
- **Bottom:** 2D and 3D product previews
  - Switch tabs to see 2D flat view or 3D perspective
  - See design overlaid on actual product

### Right Panel: Product Customization
- **Variants** - Select color/size combinations
- **Colors** - Choose product color
- **Sizes** - Pick product size (S, M, L, XL)
- **Shape/Fit** - Choose fit (standard, slim, oversized, fitted)
- **Options** - Add texture, premium finish, shipping

---

## 🤖 AI Design Studio

### Demo Mode (Default)
1. Click **🤖 AI Studio** button
2. Enter design description (e.g., "Blue geometric pattern")
3. Click **✨ Generate Design**
4. Preview appears below
5. Click **Add to Canvas** to use it

### Quick Templates
Select pre-made designs:
- Geometric Pattern
- Abstract Art
- Nature Design
- Modern Pattern

### Custom Upload
1. Switch to "Custom Upload" tab
2. Click "Choose File"
3. Select image from device
4. Image auto-adds to canvas

---

## 🎯 Design Workflow

### Step 1: Select Product
```
Go to /design-studio → Choose product → Click "Customize"
```

### Step 2: Customize Product
```
Right Panel → Select color, size, shape, options
```

### Step 3: Design Canvas
```
Left Panel Tools → Add text/images/draw
```

### Step 4: Preview Results
```
Bottom Panel → Toggle 2D/3D to see final product
```

### Step 5: Save Design
```
Top Right → Enter design name → Click "Save Design"
```

---

## 🌓 Dark/Light Mode

The app automatically detects system preference. To manually toggle:

1. Look for theme toggle in navbar (usually sun/moon icon)
2. Or set in browser DevTools Console:
```javascript
document.documentElement.setAttribute('data-theme', 'dark');
// or
document.documentElement.setAttribute('data-theme', 'light');
```

---

## 📁 Key Files & Modifications

### New Pages
| File | Purpose |
|------|---------|
| `src/pages/design/ProductSelectionPage.jsx` | Choose product |
| `src/pages/design/EnhancedDesignWorkspace.jsx` | Main design studio |

### New Components
| File | Purpose |
|------|---------|
| `src/components/design/PreviewPanel2D3D.jsx` | 2D/3D preview |
| `src/components/design/ProductCustomizer.jsx` | Customization panel |
| `src/components/design/DesignToolbar.jsx` | Design tools |
| `src/components/design/DesignElementsPanel.jsx` | Layers panel |
| `src/components/design/AIDesignGenerator.jsx` | AI design generation |

### Updated Files
| File | Changes |
|------|---------|
| `src/routes/AppRoutes.jsx` | Added new routes |
| `src/pages/design/DesignStudioPage.jsx` | Uses EnhancedDesignWorkspace |

---

## 🔧 Build & Deploy

### Development Build
```bash
npm run dev
```

### Production Build
```bash
npm run build
```

Output goes to `dist/` folder

### Preview Production Build
```bash
npm run preview
```

---

## 🐛 Troubleshooting

### Issue: "Cannot find module 'fabric'"
**Solution:** Run `npm install` again
```bash
npm install
npm run lint
```

### Issue: Canvas not showing
**Solution:** Check browser console for errors
```javascript
// In browser console
console.log(document.querySelector('canvas'));
```

### Issue: Images not loading
**Solution:** Check CORS headers
- For local development, images should load fine
- For production, ensure CORS is properly configured

### Issue: Theme not switching
**Solution:** Clear localStorage and refresh
```javascript
localStorage.clear();
location.reload();
```

---

## 📊 Current Status

### ✅ Complete
- Modern responsive UI design
- Dark/Light theme support
- Product selection page
- Design workspace with Fabric.js canvas
- 2D and 3D product previews
- Product customization panel
- Design tools (text, image, draw, delete)
- Elements/layers management
- AI design studio (demo mode)
- Design saving functionality

### ⏳ In Progress
- Backend integration testing
- API connectivity
- Real AI service integration

### 📋 Planned
- Design templates
- Undo/Redo functionality
- Collaborative editing
- Export to multiple formats

---

## 🚀 Next Steps

1. **Test the Design Studio**
   ```bash
   npm run dev
   # Navigate to http://localhost:5173/design-studio
   ```

2. **Try Creating a Design**
   - Select a product
   - Customize colors/sizes
   - Add text and images
   - Use AI to generate designs

3. **Check Responsive Design**
   - Open DevTools (F12)
   - Toggle device toolbar (Ctrl+Shift+M)
   - Test on mobile/tablet/desktop

4. **Review Component Structure**
   - Open `src/pages/design/EnhancedDesignWorkspace.jsx`
   - Check component integration
   - Review prop flow

---

## 📞 Support

### Documentation
- **Component Guide:** `IMPLEMENTATION_GUIDE.md`
- **Design Summary:** `FRONTEND_REDESIGN_SUMMARY.md`
- **This File:** `QUICKSTART.md`

### Console Debugging
```javascript
// Check Fabric canvas state
window.__fabricCanvas = fabricCanvas;
fabricCanvas.toJSON();

// Check React state
// Use React DevTools browser extension
```

---

## 🎓 Learning Resources

### Frontend Technologies
- **React:** [React Docs](https://react.dev)
- **Fabric.js:** [Fabric.js API](http://fabricjs.com/docs)
- **React Router:** [Router Docs](https://reactrouter.com)
- **CSS:** [MDN CSS Guide](https://developer.mozilla.org/en-US/docs/Web/CSS)

### Design Patterns Used
- Hooks (useState, useEffect, useRef)
- Context API (Theme, Auth)
- Controlled components
- Custom hooks
- Component composition

---

## 🎉 You're Ready!

Start designing with CustomMarket's new modern interface. Happy designing! 🚀

---

**Last Updated:** October 23, 2026  
**Version:** 1.0.0  
**Status:** Ready to Use
