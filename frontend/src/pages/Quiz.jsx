import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, ApiError } from '../api';
import { useAuth } from '../auth';
import { useToast } from '../toast';
import Bottle from '../components/Bottle';
import BookCover from '../components/BookCover';
import MedalIcon from '../components/MedalIcon';
import Mascot from '../components/Mascot';
import ProgressBar from '../components/ProgressBar';
import ItemIcon from '../components/ItemIcon';
import ShareButton from '../components/ShareButton';

const MESSAGES = {
  GOLD: 'Perfect! Every answer was right.',
  SILVER: 'Great job! Just one answer missed.',
  BRONZE: 'Nice work! The bottle is broken.',
};

/** intro -> questions (one at a time) -> breaking bottle -> medal result */
export default function Quiz() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { refresh } = useAuth();
  const toast = useToast();

  const [quiz, setQuiz] = useState(null);
  const [problem, setProblem] = useState('');
  const [step, setStep] = useState('intro'); // intro | question | breaking | result
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState({});
  const [result, setResult] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    api.get(`/api/library/${id}/quiz`).then(setQuiz).catch((e) => setProblem(e.message));
  }, [id]);

  if (problem) {
    return (
      <section className="banner narrow-banner">
        <div>
          <div className="eyebrow">THE BOTTLE IS NOT READY</div>
          <h2>Not just yet.</h2>
          <p>{problem}</p>
          <Link className="btn btn-primary" to="/library">Back to library</Link>
        </div>
        <Mascot mood="sleepy" />
      </section>
    );
  }
  if (!quiz) return <div className="muted">Preparing your quiz…</div>;

  const questions = quiz.questions;
  const q = questions[index];
  const picked = answers[q?.id];

  const submit = async () => {
    setSubmitting(true);
    try {
      const payload = questions.map((x) => ({ questionId: x.id, optionId: answers[x.id] ?? null }));
      const res = await api.post(`/api/library/${id}/quiz`, { answers: payload });
      setResult(res);
      setStep('breaking');
      setTimeout(() => {
        setStep('result');
        toast.achievements(res.newAchievements);
        refresh();
      }, res.passed ? 1400 : 600);
    } catch (err) {
      setProblem(err instanceof ApiError ? err.message : 'Something went wrong.');
    } finally {
      setSubmitting(false);
    }
  };

  const next = () => (index + 1 < questions.length ? setIndex(index + 1) : submit());

  return (
    <div className="quiz-page">
      {step === 'intro' && (
        <section className="card quiz-card center">
          <BookCover book={quiz} />
          <div className="eyebrow">BREAK THE BOTTLE</div>
          <h1>Did you really read {quiz.title}?</h1>
          <p className="muted">
            Answer {quiz.questionCount} short questions. Every correct answer counts towards your medal:
            5 gold, 4 silver, 3 bronze.
          </p>
          <div className="medal-row">
            <div><MedalIcon medal="GOLD" size={48} /><div className="small muted">5 correct</div></div>
            <div><MedalIcon medal="SILVER" size={48} /><div className="small muted">4 correct</div></div>
            <div><MedalIcon medal="BRONZE" size={48} /><div className="small muted">3 correct</div></div>
          </div>
          <div className="btn-row center-row">
            <Link className="btn btn-quiet" to="/library">Not now</Link>
            <button className="btn btn-primary" onClick={() => setStep('question')}>Start the quiz</button>
          </div>
        </section>
      )}

      {step === 'question' && (
        <section className="card quiz-card">
          <div className="quiz-top">
            <span className="eyebrow">QUESTION {index + 1} OF {questions.length}</span>
            <span className="muted small">{quiz.title}</span>
          </div>
          <ProgressBar percent={((index + (picked != null ? 1 : 0)) / questions.length) * 100} thin />
          <h2 className="quiz-q">{q.text}</h2>
          <div className="options">
            {q.options.map((o) => (
              <button key={o.id} className={`option ${picked === o.id ? 'selected' : ''}`}
                      onClick={() => setAnswers({ ...answers, [q.id]: o.id })}>
                <span className="option-dot" />{o.text}
              </button>
            ))}
          </div>
          <div className="form-actions between">
            <button className="btn btn-quiet" disabled={index === 0} onClick={() => setIndex(index - 1)}>Back</button>
            <button className="btn btn-primary" disabled={picked == null || submitting} onClick={next}>
              {index + 1 < questions.length ? 'Next question' : 'Finish quiz'}
            </button>
          </div>
        </section>
      )}

      {step === 'breaking' && (
        <section className="card quiz-card center">
          <Bottle percent={100} size={110} shake={result?.passed} cracked={!!result?.passed} />
          <p className="muted">{result?.passed ? 'The bottle is cracking…' : 'Counting your answers…'}</p>
        </section>
      )}

      {step === 'result' && result && (
        <section className="card quiz-card center">
          {result.passed ? (
            <>
              <Mascot mood="celebrating" size={130} />
              <div className="medal-pop"><MedalIcon medal={result.medal} size={110} /></div>
              <div className="eyebrow">{result.medalLabel.toUpperCase()} MEDAL</div>
              <h1>{result.correct} of {result.total} correct</h1>
              <p className="muted">{MESSAGES[result.medal]}</p>
              <div className="pill pill-green big-pill">+{result.xpAwarded} XP</div>
              {result.droppedItem && (
                <div className="drop">
                  <ItemIcon type={result.droppedItem.type} size={44} />
                  <div><b>The bottle dropped {result.droppedItem.type === 'ARMOR' ? 'an Armor' : 'a Sword'}!</b>
                    <div className="muted small">Find it in your inventory.</div></div>
                </div>
              )}
            </>
          ) : (
            <>
              <Mascot mood="sleepy" size={130} />
              <div className="eyebrow">ALMOST THERE</div>
              <h1>{result.correct} of {result.total} correct</h1>
              <p className="muted">
                You need at least 3 correct answers for a medal. Look through the book again and try once more in a few minutes.
              </p>
            </>
          )}

          <ul className="review">
            {result.review.map((r, i) => (
              <li key={r.questionId} className={r.correct ? 'ok' : 'bad'}>
                <span className="review-mark">{r.correct ? '✓' : '✕'}</span>
                <div>
                  <div className="habit-name">{i + 1}. {r.text}</div>
                  {r.correctOptionId != null && (
                    <div className="small muted">
                      Answer: {r.options.find((o) => o.id === r.correctOptionId)?.text}
                    </div>
                  )}
                </div>
              </li>
            ))}
          </ul>

          <div className="btn-row center-row">
            <button className="btn btn-secondary" onClick={() => navigate('/library')}>Back to library</button>
            {result.passed && (
              <ShareButton kind="MEDAL" refId={Number(id)} title={`${result.medalLabel} medal for ${quiz.title}`} />
            )}
            {result.passed && <button className="btn btn-primary" onClick={() => navigate('/profile')}>See my medals</button>}
          </div>
        </section>
      )}
    </div>
  );
}
