import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import BookCover from '../components/BookCover';
import Mascot from '../components/Mascot';
import ProgressBar from '../components/ProgressBar';
import { ResultPanel } from './DuelPage';

/** intro -> 5 questions with a 20 second timer -> result. The server checks the answers and the time. */
export default function DuelPlay() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { refresh } = useAuth();

  const [quiz, setQuiz] = useState(null);
  const [problem, setProblem] = useState('');
  const [step, setStep] = useState('intro'); // intro | question | sending | result
  const [index, setIndex] = useState(0);
  const [left, setLeft] = useState(20);
  const [result, setResult] = useState(null);
  const answers = useRef([]);
  const shownAt = useRef(0);
  const record = useRef(() => {});

  useEffect(() => {
    api.get(`/api/duels/${id}/play`).then(setQuiz).catch((e) => setProblem(e.message));
  }, [id]);

  const finish = async () => {
    setStep('sending');
    try {
      const res = await api.post(`/api/duels/${id}/play`, { answers: answers.current });
      setResult(res);
      refresh();
      setStep('result');
    } catch (err) {
      setProblem(err instanceof ApiError ? err.message : 'Something went wrong.');
    }
  };

  // called with an option id, or null when the time is up
  record.current = (optionId) => {
    const q = quiz.questions[index];
    answers.current.push({ questionId: q.id, optionId, millis: Date.now() - shownAt.current });
    if (index + 1 < quiz.questions.length) setIndex(index + 1);
    else finish();
  };

  useEffect(() => {
    if (step !== 'question' || !quiz) return undefined;
    const limit = quiz.secondsPerQuestion;
    shownAt.current = Date.now();
    setLeft(limit);
    const timer = setInterval(() => {
      const remaining = limit - Math.floor((Date.now() - shownAt.current) / 1000);
      if (remaining <= 0) {
        clearInterval(timer);
        record.current(null);
      } else {
        setLeft(remaining);
      }
    }, 250);
    return () => clearInterval(timer);
  }, [step, index, quiz]);

  if (problem) {
    return (
      <section className="banner narrow-banner">
        <div>
          <div className="eyebrow coral">THE DUEL CANNOT START</div>
          <h2>Not right now.</h2>
          <p>{problem}</p>
          <Link className="btn btn-primary" to={`/arena/${id}`}>Back to the duel</Link>
        </div>
        <Mascot mood="sleepy" />
      </section>
    );
  }
  if (!quiz) return <div className="muted">Preparing your questions…</div>;

  const q = quiz.questions[index];
  const limit = quiz.secondsPerQuestion;

  return (
    <div className="quiz-page">
      {step === 'intro' && (
        <section className="card quiz-card center">
          <BookCover book={quiz} />
          <div className="eyebrow coral">DUEL TIME</div>
          <h1>Questions about {quiz.title}</h1>
          <p className="muted">{quiz.questions.length} questions, {limit} seconds each. No going back. When the time is up the question counts as wrong.</p>
          <div className="btn-row center-row">
            <Link className="btn btn-quiet" to={`/arena/${id}`}>Not yet</Link>
            <button className="btn btn-coral" onClick={() => setStep('question')}>I'm ready</button>
          </div>
        </section>
      )}

      {step === 'question' && q && (
        <section className="card quiz-card">
          <div className="quiz-top">
            <span className="eyebrow coral">QUESTION {index + 1} OF {quiz.questions.length}</span>
            <span className={`timer ${left <= 5 ? 'hot' : ''}`}>{left}s</span>
          </div>
          <ProgressBar percent={(left / limit) * 100} thin />
          <h2 className="quiz-q">{q.text}</h2>
          <div className="options">
            {q.options.map((o) => (
              <button key={o.id} className="option" onClick={() => record.current(o.id)}>
                <span className="option-dot" />{o.text}
              </button>
            ))}
          </div>
        </section>
      )}

      {step === 'sending' && <section className="card quiz-card center"><Mascot mood="happy" size={110} /><p className="muted">Counting your answers…</p></section>}

      {step === 'result' && result && (
        <>
          <section className="card quiz-card center">
            <div className="eyebrow coral">YOU ANSWERED</div>
            <h1>{result.correct} of {result.total} correct</h1>
            <p className="muted">Total time {(result.totalMillis / 1000).toFixed(1)} s.</p>
            {!result.duel.open ? null : <p className="muted">Now we wait for your rival. The result will be in the arena.</p>}
          </section>
          {!result.duel.open && (
            <ResultPanel d={result.duel} them={result.duel.iAmChallenger ? result.duel.opponent : result.duel.challenger} />
          )}
          <div className="btn-row center-row"><button className="btn btn-secondary" onClick={() => navigate('/arena')}>Back to the arena</button></div>
        </>
      )}
    </div>
  );
}
