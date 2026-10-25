import Navbar from './Navbar';
import Footer from './Footer';
import SupportChatWidget from '../chat/SupportChatWidget';
import './MainLayout.css';

function MainLayout({ children }) {
  return (
    <div className="cm-layout">
      <Navbar />
      <main className="cm-layout__main">{children}</main>
      <Footer />
      <SupportChatWidget />
    </div>
  );
}

export default MainLayout;
