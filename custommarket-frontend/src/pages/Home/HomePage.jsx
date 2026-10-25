import { Link } from 'react-router-dom';
import Button from '../../components/common/Button';
import SectionHeading from '../../components/common/SectionHeading';
import './Home.css';

const CATEGORIES = [
  {
    name: 'T-Shirts',
    description: 'Everyday canvas for bold graphics, quotes and community art.',
    accent: 'cm-home__category-icon--teal',
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true">
        <path d="M8 4 4 6.5 5.5 10l2-.8V20h9V9.2l2 .8L20 6.5 16 4a4 4 0 0 1-8 0Z" strokeLinejoin="round" />
      </svg>
    ),
  },
  {
    name: 'Hoodies',
    description: 'Cozy staples customized with prints, embroidery and colorways.',
    accent: 'cm-home__category-icon--amber',
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true">
        <path d="M9 4a3 3 0 0 1 6 0c2.5.8 4 2.6 4 5v11h-4v-6M9 4C6.5 4.8 5 6.6 5 9v11h4v-6M9 4c0 2 1.3 3.5 3 3.5S15 6 15 4" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    ),
  },
  {
    name: 'Watches',
    description: 'Dials, straps and engravings designed to match your style.',
    accent: 'cm-home__category-icon--plum',
    icon: (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true">
        <circle cx="12" cy="12" r="5.5" />
        <path d="M12 9.5V12l1.8 1.8M9.5 6.8 9 3h6l-.5 3.8M9.5 17.2 9 21h6l-.5-3.8" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    ),
  },
];

const STEPS = [
  {
    number: '01',
    title: 'Customize',
    text: 'Pick a product in the Design Studio and make it yours with colors, graphics and text.',
  },
  {
    number: '02',
    title: 'Share',
    text: 'Publish your design to the community and gather feedback from other creators.',
  },
  {
    number: '03',
    title: 'Discover',
    text: 'Browse designs the community loves and find products made for people like you.',
  },
  {
    number: '04',
    title: 'Shop',
    text: 'Order community designs or your own creations directly from the marketplace.',
  },
];

const COMMUNITY_DESIGNS = [
  { title: 'Midnight Waves Tee', author: 'Aarav S.', likes: 214, tone: 'cm-home__design--one' },
  { title: 'Campus Code Hoodie', author: 'Meera K.', likes: 187, tone: 'cm-home__design--two' },
  { title: 'Sunrise Dial Watch', author: 'Rohan D.', likes: 156, tone: 'cm-home__design--three' },
  { title: 'Retro Grid Tee', author: 'Ishita P.', likes: 143, tone: 'cm-home__design--four' },
];

function HomePage() {
  return (
    <>
      <section className="cm-home__hero">
        <div className="cm-container cm-home__hero-grid">
          <div className="cm-home__hero-copy">
            <span className="cm-eyebrow">Community-driven marketplace</span>
            <h1 className="cm-home__hero-title">Design. Customize. Share. Shop.</h1>
            <p className="cm-home__hero-subtitle">
              Create unique products, share your designs with the community, and discover products
              made for you.
            </p>
            <div className="cm-home__hero-actions">
              <Button to="/marketplace" variant="primary" size="lg">
                Explore Marketplace
              </Button>
              <Button to="/design-studio" variant="outline" size="lg">
                Create a Design
              </Button>
            </div>
            <ul className="cm-home__hero-stats">
              <li>
                <strong>Design Studio</strong>
                <span>Interactive live customizer</span>
              </li>
              <li>
                <strong>3 Categories</strong>
                <span>T-Shirts, Hoodies &amp; Watches</span>
              </li>
              <li>
                <strong>Community</strong>
                <span>Share, discover &amp; remix</span>
              </li>
            </ul>
          </div>

          <div className="cm-home__hero-visual" aria-hidden="true">
            <div className="cm-home__hero-card cm-home__hero-card--main">
              <div className="cm-home__hero-swatch" />
              <div className="cm-home__hero-card-lines">
                <span className="cm-home__hero-line cm-home__hero-line--wide" />
                <span className="cm-home__hero-line" />
              </div>
            </div>
            <div className="cm-home__hero-badge cm-home__hero-badge--top">Shared with the community</div>
            <div className="cm-home__hero-badge cm-home__hero-badge--bottom">Added to cart</div>
          </div>
        </div>
      </section>

      <section className="cm-section cm-section--surface">
        <div className="cm-container">
          <SectionHeading
            eyebrow="Categories"
            title="Start with a product you love"
            subtitle="Three categories, endless ways to make them yours."
          />
          <div className="cm-home__categories">
            {CATEGORIES.map((category) => (
              <Link key={category.name} to="/marketplace" className="cm-home__category">
                <span className={`cm-home__category-icon ${category.accent}`}>{category.icon}</span>
                <h3>{category.name}</h3>
                <p>{category.description}</p>
                <span className="cm-home__category-cta">Browse designs &rarr;</span>
              </Link>
            ))}
          </div>
        </div>
      </section>

      <section className="cm-section">
        <div className="cm-container">
          <SectionHeading
            eyebrow="How it works"
            title="From idea to order in four steps"
            subtitle="CustomMarket connects creation, community and commerce in one place."
          />
          <ol className="cm-home__steps">
            {STEPS.map((step) => (
              <li key={step.number} className="cm-home__step">
                <span className="cm-home__step-number">{step.number}</span>
                <h3>{step.title}</h3>
                <p>{step.text}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className="cm-section cm-section--surface">
        <div className="cm-container">
          <SectionHeading
            eyebrow="Community"
            title="Made by the Community"
            subtitle="Real designs from real creators — liked, remixed and ordered by everyone."
          />
          <div className="cm-home__designs">
            {COMMUNITY_DESIGNS.map((design) => (
              <article key={design.title} className="cm-home__design">
                <div className={`cm-home__design-thumb ${design.tone}`} />
                <div className="cm-home__design-meta">
                  <div>
                    <h3>{design.title}</h3>
                    <p>by {design.author}</p>
                  </div>
                  <span className="cm-home__design-likes">
                    <svg viewBox="0 0 24 24" width="15" height="15" fill="currentColor" aria-hidden="true">
                      <path d="M12 20.5s-7.5-4.7-7.5-10A4.3 4.3 0 0 1 12 7.6a4.3 4.3 0 0 1 7.5 2.9c0 5.3-7.5 10-7.5 10Z" />
                    </svg>
                    {design.likes}
                  </span>
                </div>
              </article>
            ))}
          </div>
          <div className="cm-home__designs-cta">
            <Button to="/community" variant="outline">
              Visit the Community
            </Button>
          </div>
        </div>
      </section>

      <section className="cm-home__cta">
        <div className="cm-container cm-home__cta-inner">
          <h2>Ready to make something yours?</h2>
          <p>
            Join CustomMarket today — design your first product, share it with the community and
            turn your creativity into something people can wear.
          </p>
          <div className="cm-home__cta-actions">
            <Button to="/register" variant="light" size="lg">
              Get Started Free
            </Button>
            <Button to="/design-studio" variant="ghost" size="lg" className="cm-home__cta-ghost">
              Open Design Studio
            </Button>
          </div>
        </div>
      </section>
    </>
  );
}

export default HomePage;
