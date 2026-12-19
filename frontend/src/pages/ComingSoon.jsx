import { Link } from 'react-router-dom';
import Mascot from '../components/Mascot';

export default function ComingSoon({ title }) {
  return (
    <section className="banner narrow-banner">
      <div>
        <div className="eyebrow">COMING SOON</div>
        <h2>{title} is next on the quest.</h2>
        <p>Your Questling is working on it. Come back soon!</p>
        <Link className="btn btn-primary" to="/dashboard">Back to dashboard</Link>
      </div>
      <Mascot mood="sleepy" />
    </section>
  );
}
