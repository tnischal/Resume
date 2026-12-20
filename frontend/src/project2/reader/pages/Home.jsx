import FeatherMark from '../components/FeatherMark.jsx';
import { ArrowRightIcon, BookIcon, OpenBookIcon, SearchIcon } from '../components/Icons.jsx';
import { KEYS, readJson } from '../lib/storage.js';
import { Link } from '../lib/router.jsx';

function lastRead() {
  const saved = readJson(KEYS.last, null);
  if (!saved || !saved.bookId || !saved.prakaranId) return null;
  return saved;
}

export default function Home() {
  const last = lastRead();
  return (
    <>
      <section className="hero">
        <div className="hero__inner">
          <div className="hero__copy">
            <h1 className="hero__title">श्री तारतम सागर</h1>
            <p className="hero__lead hero__lead--long">
                Welcome to the digital home of the sacred scriptures of Shree Nijananda Sampradaya.
                Explore the divine revelations of Shree Prannathji—including Shree Tartam Sagar—alongside
                the profound works of Shree Laldas Maharaj Ji, such as Shree Bitak Saheb, Shree Braj Raas Waaka,
                Shree Badi Vrit, and Mojaja.
            </p>
            <div className="hero__actions">
              <Link to="/books" className="btn btn--gold btn--lg"><BookIcon /> Tartam Sagar</Link>
              <Link to="/read" className="btn btn--ghost btn--lg"><OpenBookIcon /> Tartam Sagar with Meaning</Link>
              <Link to="/search" className="btn btn--ghost btn--lg"><SearchIcon /> Search Chaupaai</Link>
            </div>
            {last && (
              <p className="hero__resume">
                Pick up where you left off:{' '}
                <Link to={last.page === 'books'
                  ? `/books/${last.bookId}?chapter=${last.prakaranId}`
                  : `/read/${last.bookId}/${last.prakaranId}`}>
                  {last.bookName} — {last.prakaranId}. {last.prakaranName}
                </Link>
              </p>
            )}
          </div>
          <FeatherMark className="hero__feather" />
        </div>

      </section>

      <section className="section about">
        <div className="section__inner about__grid">
          <div>
            <h2 className="section__title">About us</h2>
            <p className="prose">
                Read, explore, and reflect. This free digital sanctuary was created so that anyone can open Shree Tartam Sagar
                on the phone or laptop, read comfortably, and find any verse within seconds.
                From structuring the chapters to translating the meanings, every detail was lovingly built and
                refined with the help of AI to serve readers worldwide.
            </p>
            <p className="prose">
                Read the sacred Chaupais in Devnagari, Gujarati, or English script.
                Detailed verse meanings are currently available in Nepali, Hindi, and English,
                with Gujarati translations coming soon in future updates.
            </p>
          </div>
          <aside className="note" aria-label="About the meanings">
            <h3 className="note__title">About the meanings</h3>
            <p>
                Verse meanings are AI-generated and subject to periodic updates.
                If you notice any mistakes, please report them to
                <a href="mailto:nischal.timsinaa@gmail.com"> nischal.timsinaa@gmail.com </a>
                and they will be fixed in an upcoming release.
            </p>
          </aside>
        </div>
      </section>

      <section className="section closing">
        <div className="section__inner closing__inner">
          <h2 className="closing__title">Begin with a chapter, or look up a word.</h2>
          <div className="closing__actions">
            <Link to="/books" className="btn btn--primary btn--lg">Tartam Sagar <ArrowRightIcon /></Link>
            <Link to="/read" className="btn btn--outline btn--lg">Tartam Sagar with Meaning</Link>
            <Link to="/search" className="btn btn--outline btn--lg">Search Chaupaai</Link>
          </div>
        </div>
      </section>
    </>
  );
}
